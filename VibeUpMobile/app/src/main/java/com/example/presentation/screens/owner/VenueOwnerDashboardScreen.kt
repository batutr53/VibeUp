package com.example.presentation.screens.owner

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ToggleOff
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.aistudio.vibeup.shared.ReservationOperationsPolicy
import com.aistudio.vibeup.shared.SharedReservationActionDecision
import com.aistudio.vibeup.shared.SharedVenue
import com.aistudio.vibeup.shared.VenueQualityScorer
import com.example.domain.mapper.toSharedModel
import com.example.domain.model.VenueOwnerDashboard
import com.example.domain.model.VenueOwnerCalendarDay
import com.example.domain.model.VenueOwnerReservationOperation
import com.example.domain.model.VenueOwnerReservation
import com.example.domain.model.VenueOwnerVenue
import com.example.domain.model.VenueSlot
import com.example.domain.model.Venue
import com.example.presentation.components.ErrorState
import com.example.presentation.viewmodel.AppViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueOwnerDashboardScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onVenueClick: (String) -> Unit,
    onReservationClick: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val dashboard by viewModel.venueOwnerDashboard.collectAsState()
    val reservations by viewModel.venueOwnerReservations.collectAsState()
    val calendarDays by viewModel.venueOwnerCalendar.collectAsState()
    val ownerSlots by viewModel.venueOwnerSlots.collectAsState()
    val selectedOwnerVenueId by viewModel.selectedOwnerVenueId.collectAsState()
    val profileFeedback by viewModel.profileFeedback.collectAsState()
    val canUseOwnerTools = BuildConfig.DEBUG || currentUser?.role == "VenueOwner" || currentUser?.role == "Admin"

    LaunchedEffect(Unit) {
        viewModel.refreshProfileFeatures()
    }

    LaunchedEffect(dashboard, selectedOwnerVenueId, currentUser?.role) {
        val resolvedDashboard = dashboard ?: return@LaunchedEffect
        if (canUseOwnerTools && selectedOwnerVenueId == null) {
            resolvedDashboard.venues.firstOrNull()?.let { venue ->
                viewModel.selectOwnerVenue(venue.id, LocalDate.now().toString())
            }
        }
    }

    LaunchedEffect(profileFeedback) {
        profileFeedback?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearProfileFeedback()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Mekan Sahibi Paneli",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        when {
            currentUser == null -> {
                ErrorState(
                    message = "Kullanıcı bilgisi alınamadı.",
                    onRetry = { viewModel.refreshProfileFeatures() },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            dashboard == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                VenueOwnerDashboardContent(
                    dashboard = dashboard!!,
                    ownerName = currentUser!!.fullName,
                    canManageOperations = canUseOwnerTools,
                    reservations = reservations,
                    calendarDays = calendarDays,
                    ownerSlots = ownerSlots,
                    selectedOwnerVenueId = selectedOwnerVenueId,
                    modifier = Modifier.padding(innerPadding),
                    onVenueClick = onVenueClick,
                    onLoadOperations = viewModel::loadVenueOwnerOperations,
                    onSelectOwnerVenue = viewModel::selectOwnerVenue,
                    onCreateOwnerSlot = viewModel::createOwnerSlot,
                    onCreateOwnerSlotSchedule = viewModel::createOwnerSlotSchedule,
                    onCopyOwnerSlotSchedule = viewModel::copyOwnerSlotSchedule,
                    onCreateVenue = viewModel::createOwnerVenue,
                    onUploadVenueProof = viewModel::uploadOwnerVenueProof,
                    onSetOwnerSlotAvailability = viewModel::setOwnerSlotAvailability,
                    onCancelReservation = viewModel::cancelOwnerReservation,
                    onCollectRemainingPayment = viewModel::collectOwnerRemainingPayment,
                    onCompleteReservation = viewModel::completeOwnerReservation,
                    onMarkNoShow = viewModel::markOwnerReservationNoShow,
                    onManualRefund = viewModel::manualRefundOwnerReservation,
                    onReservationClick = onReservationClick
                )
            }
        }
    }
}

private fun venueApprovalLabel(status: String, isActive: Boolean): String = when (status) {
    "Taslak", "Draft" -> "Taslak"
    "Onay Bekliyor", "PendingReview" -> "Onay bekliyor"
    "Onaylandı", "Approved" -> "Yayında"
    "Reddedildi", "Rejected" -> "Reddedildi"
    "Askıya Alındı", "Suspended" -> "Askıda"
    else -> status.ifBlank { if (isActive) "Aktif" else "Pasif" }
}

private fun venueApprovalHint(venue: VenueOwnerVenue): String = when (venueApprovalLabel(venue.approvalStatus, venue.isActive)) {
    "Taslak" -> "Başvuruyu onaya göndermek için sahiplik kanıtı yükle."
    "Onay bekliyor" -> "Kanıt admin incelemesinde. Onaylanınca saha rezervasyona açılacak."
    "Yayında" -> "Saha yayında; slot ve rezervasyon operasyonlarını yönetebilirsin."
    "Reddedildi" -> venue.verificationNote ?: "Başvuru reddedildi. Güncel kanıt yükleyerek tekrar incelemeye gönderebilirsin."
    "Askıda" -> venue.verificationNote ?: "Saha geçici olarak askıda. Admin incelemesi gerekiyor."
    else -> venue.verificationNote ?: if (venue.hasOwnershipProof) "Kanıt admin onayında." else "Yayına almak için sahiplik kanıtı gerekli."
}

private data class VenueQualityScore(
    val score: Int,
    val label: String,
    val missing: List<String>,
    val strengths: List<String>
)

private fun calculateVenueQualityScore(venue: VenueOwnerVenue): VenueQualityScore {
    val sharedScore = VenueQualityScorer.score(venue.toSharedVenue())
    return VenueQualityScore(
        score = sharedScore.score,
        label = sharedScore.label,
        missing = sharedScore.missingSignals,
        strengths = sharedScore.strongSignals
    )
}

private fun VenueOwnerVenue.toSharedVenue(): SharedVenue = SharedVenue(
    id = id,
    name = name,
    isVerified = isVerified,
    hasOwnershipProof = hasOwnershipProof,
    totalSlots = totalSlots,
    reservedSlots = reservedSlots,
    pricePerHour = pricePerHour,
    occupancyRate = occupancyRate,
    upcomingReservationCount = upcomingReservationCount
)

@Composable
private fun VenueOwnerDashboardContent(
    dashboard: VenueOwnerDashboard,
    ownerName: String,
    canManageOperations: Boolean,
    reservations: List<VenueOwnerReservationOperation>,
    calendarDays: List<VenueOwnerCalendarDay>,
    ownerSlots: List<VenueSlot>,
    selectedOwnerVenueId: String?,
    modifier: Modifier = Modifier,
    onVenueClick: (String) -> Unit,
    onLoadOperations: (String?, String?, String?, Boolean?) -> Unit,
    onSelectOwnerVenue: (String, String?) -> Unit,
    onCreateOwnerSlot: (String, String, String, Double, String?) -> Unit,
    onCreateOwnerSlotSchedule: (String, String, String, String, Double) -> Unit,
    onCopyOwnerSlotSchedule: (String, String, String) -> Unit,
    onCreateVenue: (Venue, ByteArray?, String?, String?, String?) -> Unit,
    onUploadVenueProof: (String, ByteArray, String, String?, String?) -> Unit,
    onSetOwnerSlotAvailability: (String, Boolean, String, String?) -> Unit,
    onCancelReservation: (String, String?, String?, String?) -> Unit,
    onCollectRemainingPayment: (String, String?, String?) -> Unit,
    onCompleteReservation: (String, String?, String?) -> Unit,
    onMarkNoShow: (String, String?, String?, String?) -> Unit,
    onManualRefund: (String, Double, String?, String?, String?) -> Unit,
    onReservationClick: (String) -> Unit
) {
    val sections = if (canManageOperations) listOf("Özet", "Operasyon") else listOf("Özet")
    val operationFilters = listOf("Bugün", "Yaklaşan", "Ödeme Bekleyen", "Tümü")
    val (selectedSection, setSelectedSection) = remember { mutableStateOf(sections.first()) }
    val (selectedFilter, setSelectedFilter) = remember { mutableStateOf(operationFilters.first()) }
    val slotDates = remember {
        listOf(LocalDate.now(), LocalDate.now().plusDays(1), LocalDate.now().plusDays(2))
    }
    val (selectedSlotDate, setSelectedSlotDate) = remember { mutableStateOf(slotDates.first()) }
    val (slotStartHour, setSlotStartHour) = remember { mutableStateOf("18:00") }
    val (slotEndHour, setSlotEndHour) = remember { mutableStateOf("19:00") }
    val (slotPrice, setSlotPrice) = remember { mutableStateOf("1200") }
    val (reservationToCancel, setReservationToCancel) = remember { mutableStateOf<VenueOwnerReservationOperation?>(null) }
    val (cancelReason, setCancelReason) = remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (venueName, setVenueName) = remember { mutableStateOf("") }
    val (venueType, setVenueType) = remember { mutableStateOf("Halı Saha") }
    val (venueDescription, setVenueDescription) = remember { mutableStateOf("") }
    val (venueCity, setVenueCity) = remember { mutableStateOf("Istanbul") }
    val (venueDistrict, setVenueDistrict) = remember { mutableStateOf("") }
    val (venueAddress, setVenueAddress) = remember { mutableStateOf("") }
    val (venuePrice, setVenuePrice) = remember { mutableStateOf("1200") }
    val (venueLatitude, setVenueLatitude) = remember { mutableStateOf("") }
    val (venueLongitude, setVenueLongitude) = remember { mutableStateOf("") }
    val (proofBytes, setProofBytes) = remember { mutableStateOf<ByteArray?>(null) }
    val (proofFileName, setProofFileName) = remember { mutableStateOf<String?>(null) }
    val (proofDocumentType, setProofDocumentType) = remember { mutableStateOf("Tapu") }
    val (proofExpiresAt, setProofExpiresAt) = remember { mutableStateOf("") }
    val (proofTargetVenueId, setProofTargetVenueId) = remember { mutableStateOf<String?>(null) }
    val (showProofMetadataDialog, setShowProofMetadataDialog) = remember { mutableStateOf(false) }
    val proofPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                Toast.makeText(context, "Kanıt dosyası okunamadı.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "ownership-proof"
            val targetVenueId = proofTargetVenueId
            if (targetVenueId != null) {
                onUploadVenueProof(targetVenueId, bytes, fileName, proofDocumentType, proofExpiresAt.takeIf { it.isNotBlank() })
                setProofTargetVenueId(null)
            } else {
                setProofBytes(bytes)
                setProofFileName(fileName)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Column {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Operasyon görünümü",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Merhaba $ownerName",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Mekanların doluluk, gelir ve son rezervasyon akışını tek ekrandan izle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OwnerMetricCard(
                    title = "Mekan",
                    value = dashboard.venueCount.toString(),
                    helper = "aktif portföy",
                    icon = Icons.Default.Storefront,
                    modifier = Modifier.weight(1f)
                )
                OwnerMetricCard(
                    title = "Aktif Slot",
                    value = dashboard.activeSlotCount.toString(),
                    helper = "satışta olan",
                    icon = Icons.Default.Schedule,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OwnerMetricCard(
                    title = "Bugün",
                    value = dashboard.todayReservationCount.toString(),
                    helper = "rezervasyon",
                    icon = Icons.Default.CalendarMonth,
                    modifier = Modifier.weight(1f)
                )
                OwnerMetricCard(
                    title = "Aylık Tahmin",
                    value = "${dashboard.monthlyRevenueEstimate.toInt()} ₺",
                    helper = "beklenen gelir",
                    icon = Icons.Default.QueryStats,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OwnerMetricCard(
                    title = "Yaklaşan",
                    value = dashboard.upcomingReservationCount.toString(),
                    helper = "aksiyon takibi",
                    icon = Icons.Default.EventAvailable,
                    modifier = Modifier.weight(1f)
                )
                OwnerMetricCard(
                    title = "Bekleyen Ödeme",
                    value = dashboard.pendingPaymentCount.toString(),
                    helper = "takip edilmeli",
                    icon = Icons.Default.WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            InsightStrip(dashboard = dashboard)
            OwnerOperationsCenterCard(dashboard = dashboard)
            TopVenueHighlight(dashboard = dashboard, onVenueClick = onVenueClick)
            RevenueTrendCard(dashboard = dashboard)
            ReservationStatusOverview(dashboard = dashboard)

            SectionTitle("Mekanlarım")
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sections.forEach { section ->
                        val selected = section == selectedSection
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { setSelectedSection(section) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(section, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            if (selectedSection == "Özet") {
                CreateVenueVerificationCard(
                    name = venueName,
                    type = venueType,
                    description = venueDescription,
                    city = venueCity,
                    district = venueDistrict,
                    address = venueAddress,
                    price = venuePrice,
                    latitude = venueLatitude,
                    longitude = venueLongitude,
                    proofFileName = proofFileName,
                    proofDocumentType = proofDocumentType,
                    proofExpiresAt = proofExpiresAt,
                    onNameChange = setVenueName,
                    onTypeChange = setVenueType,
                    onDescriptionChange = setVenueDescription,
                    onCityChange = setVenueCity,
                    onDistrictChange = setVenueDistrict,
                    onAddressChange = setVenueAddress,
                    onPriceChange = setVenuePrice,
                    onLatitudeChange = setVenueLatitude,
                    onLongitudeChange = setVenueLongitude,
                    onCoordinatesChange = { lat, lng ->
                        setVenueLatitude(String.format(java.util.Locale.US, "%.6f", lat))
                        setVenueLongitude(String.format(java.util.Locale.US, "%.6f", lng))
                    },
                    onProofDocumentTypeChange = setProofDocumentType,
                    onProofExpiresAtChange = setProofExpiresAt,
                    onPickProof = { proofPicker.launch("*/*") },
                    onSubmit = {
                        val parsedPrice = venuePrice.toDoubleOrNull() ?: 0.0
                        val parsedLatitude = venueLatitude.replace(',', '.').toDoubleOrNull()
                        val parsedLongitude = venueLongitude.replace(',', '.').toDoubleOrNull()
                        if (venueName.isBlank() || venueDescription.length < 20 || venueDistrict.isBlank() || venueAddress.isBlank() || parsedPrice <= 0 || parsedLatitude == null || parsedLatitude !in -90.0..90.0 || parsedLongitude == null || parsedLongitude !in -180.0..180.0 || proofBytes == null) {
                            Toast.makeText(context, "Mekan bilgileri, koordinatlar, 20+ karakter açıklama, fiyat ve kanıt zorunlu.", Toast.LENGTH_SHORT).show()
                            return@CreateVenueVerificationCard
                        }
                        onCreateVenue(
                            Venue(
                                id = "",
                                name = venueName.trim(),
                                type = venueType,
                                description = venueDescription.trim(),
                                city = venueCity.trim(),
                                district = venueDistrict.trim(),
                                address = venueAddress.trim(),
                                latitude = parsedLatitude,
                                longitude = parsedLongitude,
                                imageUrl = "",
                                rating = 0.0,
                                pricePerHour = parsedPrice,
                                availableSlots = emptyList()
                            ),
                            proofBytes,
                            proofFileName,
                            proofDocumentType,
                            proofExpiresAt.takeIf { it.isNotBlank() }
                        )
                        setVenueName("")
                        setVenueDescription("")
                        setVenueDistrict("")
                        setVenueAddress("")
                        setVenueLatitude("")
                        setVenueLongitude("")
                        setProofBytes(null)
                        setProofFileName(null)
                    }
                )

                if (dashboard.venues.isEmpty()) {
                    EmptyOwnerState(
                        title = "Henüz mekan görünmüyor",
                        description = "İlk mekanını eklediğinde slot ve rezervasyon performansı burada listelenecek."
                    )
                } else {
                    dashboard.venues.forEach { venue ->
                        VenuePerformanceCard(
                            venue = venue,
                            onClick = { onVenueClick(venue.id) },
                            onUploadProof = {
                                setProofTargetVenueId(venue.id)
                                setShowProofMetadataDialog(true)
                            }
                        )
                    }
                }

                SectionTitle("Son Rezervasyonlar")
                if (dashboard.recentReservations.isEmpty()) {
                    EmptyOwnerState(
                        title = "Rezervasyon bulunamadı",
                        description = "Yeni rezervasyonlar geldiğinde buradan takip edebilirsin."
                    )
                } else {
                    dashboard.recentReservations.forEach { reservation ->
                        RecentReservationCard(reservation = reservation)
                    }
                }
            } else {
                OperationsCalendarCard(calendarDays = calendarDays)
                SectionTitle("Operasyon Filtreleri")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    operationFilters.forEach { filter ->
                        val selected = filter == selectedFilter
                        ReservationBadge(
                            label = filter,
                            tone = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.clickable {
                                setSelectedFilter(filter)
                                when (filter) {
                                    "Bugün" -> onLoadOperations(null, null, java.time.LocalDate.now().toString(), null)
                                    "Yaklaşan" -> onLoadOperations(null, null, null, true)
                                    "Ödeme Bekleyen" -> onLoadOperations(null, "PendingPayment", null, null)
                                    else -> onLoadOperations(null, null, null, null)
                                }
                            }
                        )
                    }
                }

                if (reservations.isEmpty()) {
                    EmptyOwnerState(
                        title = "Filtreye uygun rezervasyon yok",
                        description = "Farklı bir filtre dene veya yeni rezervasyonların gelmesini bekle."
                    )
                } else {
                    reservations.forEach { reservation ->
                        VenueOwnerOperationCard(
                            reservation = reservation,
                            onOpenDetail = { onReservationClick(reservation.id) },
                            onCancelReservation = { setReservationToCancel(reservation) },
                            onCollectRemainingPayment = {
                                onCollectRemainingPayment(reservation.id, reservation.venueId, null)
                            },
                            onCompleteReservation = {
                                onCompleteReservation(reservation.id, reservation.venueId, null)
                            },
                            onMarkNoShow = {
                                onMarkNoShow(reservation.id, "Musteri rezervasyon saatinde gelmedi.", reservation.venueId, null)
                            },
                            onManualRefund = {
                                onManualRefund(reservation.id, reservation.refundAmount, "Owner manuel iade", reservation.venueId, null)
                            }
                        )
                    }
                }

                SlotOperationsCard(
                    venues = dashboard.venues,
                    selectedVenueId = selectedOwnerVenueId,
                    selectedDate = selectedSlotDate,
                    availableDates = slotDates,
                    slots = ownerSlots,
                    slotStartHour = slotStartHour,
                    slotEndHour = slotEndHour,
                    slotPrice = slotPrice,
                    onSelectVenue = { venueId ->
                        onSelectOwnerVenue(venueId, selectedSlotDate.toString())
                    },
                    onSelectDate = { date ->
                        setSelectedSlotDate(date)
                        selectedOwnerVenueId?.let { onSelectOwnerVenue(it, date.toString()) }
                    },
                    onSlotStartChange = setSlotStartHour,
                    onSlotEndChange = setSlotEndHour,
                    onSlotPriceChange = setSlotPrice,
                    onCreateSlot = {
                        val venueId = selectedOwnerVenueId ?: return@SlotOperationsCard
                        val price = slotPrice.toDoubleOrNull() ?: return@SlotOperationsCard
                        val startIso = buildUtcIso(selectedSlotDate, slotStartHour)
                        val endIso = buildUtcIso(selectedSlotDate, slotEndHour)
                        onCreateOwnerSlot(venueId, startIso, endIso, price, selectedSlotDate.toString())
                    },
                    onCreateDailySchedule = {
                        val venueId = selectedOwnerVenueId ?: return@SlotOperationsCard
                        val price = slotPrice.toDoubleOrNull() ?: return@SlotOperationsCard
                        onCreateOwnerSlotSchedule(venueId, selectedSlotDate.toString(), slotStartHour, slotEndHour, price)
                    },
                    onCopyNextWeek = {
                        val venueId = selectedOwnerVenueId ?: return@SlotOperationsCard
                        val sourceWeek = selectedSlotDate.minusDays((selectedSlotDate.dayOfWeek.value - 1).toLong())
                        onCopyOwnerSlotSchedule(venueId, sourceWeek.toString(), sourceWeek.plusWeeks(1).toString())
                    },
                    onCreatePeakSlots = {
                        val venueId = selectedOwnerVenueId ?: return@SlotOperationsCard
                        val price = slotPrice.toDoubleOrNull() ?: return@SlotOperationsCard
                        listOf("18:00" to "19:00", "19:00" to "20:00", "20:00" to "21:00").forEach { (start, end) ->
                            onCreateOwnerSlot(
                                venueId,
                                buildUtcIso(selectedSlotDate, start),
                                buildUtcIso(selectedSlotDate, end),
                                price,
                                selectedSlotDate.toString()
                            )
                        }
                    },
                    onToggleSlot = { slot ->
                        val venueId = selectedOwnerVenueId ?: return@SlotOperationsCard
                        if (!slot.isReserved) {
                            onSetOwnerSlotAvailability(slot.id, !slot.isAvailable, venueId, selectedSlotDate.toString())
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(104.dp))
        }
    }

    reservationToCancel?.let { reservation ->
        AlertDialog(
            onDismissRequest = {
                setReservationToCancel(null)
                setCancelReason("")
            },
            title = { Text("Rezervasyonu iptal et") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${reservation.customerFullName} için ${reservation.venueName} rezervasyonu iptal edilecek.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    ReservationBadge(
                        label = if (reservation.refundAmount > 0) {
                            "${reservation.refundAmount.toInt()} ₺ kapora iadesi işlenecek"
                        } else {
                            "Henüz ödeme alınmadı, slot doğrudan açılacak"
                        },
                        tone = if (reservation.refundAmount > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = setCancelReason,
                        label = { Text("Operasyon notu") },
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = { Text("Bu not müşteriye bildirim mesajında gösterilebilir.") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelReservation(
                            reservation.id,
                            cancelReason.takeIf { it.isNotBlank() },
                            reservation.venueId,
                            null
                        )
                        setReservationToCancel(null)
                        setCancelReason("")
                    }
                ) {
                    Text("İptal Et")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        setReservationToCancel(null)
                        setCancelReason("")
                    }
                ) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showProofMetadataDialog) {
        AlertDialog(
            onDismissRequest = { setShowProofMetadataDialog(false); setProofTargetVenueId(null) },
            title = { Text("Kanıt bilgileri") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(proofDocumentType, setProofDocumentType, label = { Text("Belge türü: Tapu, Kira, İşletme") })
                    OutlinedTextField(proofExpiresAt, setProofExpiresAt, label = { Text("Geçerlilik bitişi (opsiyonel, YYYY-MM-DD)") })
                }
            },
            confirmButton = { Button(onClick = { setShowProofMetadataDialog(false); proofPicker.launch("*/*") }) { Text("Dosya Seç") } },
            dismissButton = { TextButton(onClick = { setShowProofMetadataDialog(false); setProofTargetVenueId(null) }) { Text("Vazgeç") } }
        )
    }
}

@Composable
private fun CreateVenueVerificationCard(
    name: String,
    type: String,
    description: String,
    city: String,
    district: String,
    address: String,
    price: String,
    latitude: String,
    longitude: String,
    proofFileName: String?,
    proofDocumentType: String,
    proofExpiresAt: String,
    onNameChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onDistrictChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onCoordinatesChange: (Double, Double) -> Unit,
    onProofDocumentTypeChange: (String) -> Unit,
    onProofExpiresAtChange: (String) -> Unit,
    onPickProof: () -> Unit,
    onSubmit: () -> Unit
) {
    val hasBasics = name.isNotBlank() && description.trim().length >= 20 && price.toDoubleOrNull()?.let { it > 0 } == true
    val hasAddress = city.isNotBlank() && district.isNotBlank() && address.trim().length >= 10
    val hasCoordinates = latitude.replace(',', '.').toDoubleOrNull()?.let { it in -90.0..90.0 } == true &&
        longitude.replace(',', '.').toDoubleOrNull()?.let { it in -180.0..180.0 } == true
    val hasProof = !proofFileName.isNullOrBlank() && proofDocumentType.isNotBlank()
    val readinessItems = listOf(
        "Temel bilgiler" to hasBasics,
        "Adres" to hasAddress,
        "Harita konumu" to hasCoordinates,
        "Sahiplik kanıtı" to hasProof
    )
    val completedCount = readinessItems.count { it.second }
    val isReady = completedCount == readinessItems.size

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Yeni mekan doğrulaması", fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Tapu, kira sözleşmesi veya işletme belgesi yüklenmeden saha yayına alınmaz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f)
                    )
                }
            }

            VenueApplicationReadiness(
                completedCount = completedCount,
                totalCount = readinessItems.size,
                items = readinessItems
            )

            VenueFormSection(
                title = "1. Temel bilgiler",
                description = "Kullanıcının listede göreceği ad, saha türü ve kısa açıklama."
            ) {
                OutlinedTextField(value = name, onValueChange = onNameChange, label = { Text("Mekan adı") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = type, onValueChange = onTypeChange, label = { Text("Tür") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = price, onValueChange = onPriceChange, label = { Text("Saatlik TL") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Açıklama") },
                    supportingText = { Text("${description.length}/20 minimum") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            VenueFormSection(
                title = "2. Konum",
                description = "Haritada pin seç; koordinatlar otomatik dolar. Adres kullanıcıya gösterilir."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = city, onValueChange = onCityChange, label = { Text("Şehir") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = district, onValueChange = onDistrictChange, label = { Text("İlçe") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = address, onValueChange = onAddressChange, label = { Text("Açık adres") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = latitude, onValueChange = onLatitudeChange, label = { Text("Enlem") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = longitude, onValueChange = onLongitudeChange, label = { Text("Boylam") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                VenueLocationPicker(
                    latitude = latitude,
                    longitude = longitude,
                    onCoordinatesChange = onCoordinatesChange
                )
            }

            VenueFormSection(
                title = "3. Sahiplik kanıtı",
                description = "Başvuru admin onayına düşer; onaylanınca saha rezervasyona açılır."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = proofDocumentType, onValueChange = onProofDocumentTypeChange, label = { Text("Belge türü") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = proofExpiresAt, onValueChange = onProofExpiresAtChange, label = { Text("Bitiş YYYY-MM-DD") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onPickProof, modifier = Modifier.weight(1f)) {
                        Text(proofFileName ?: "Kanıt yükle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(onClick = onSubmit, enabled = isReady, modifier = Modifier.weight(1f)) {
                        Text("Onaya Gönder")
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueApplicationReadiness(
    completedCount: Int,
    totalCount: Int,
    items: List<Pair<String, Boolean>>
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Başvuru hazırlığı", fontWeight = FontWeight.Bold)
                Text("$completedCount/$totalCount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(
                progress = { completedCount.toFloat() / totalCount.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            FlowLikeRow {
                items.forEach { (label, done) ->
                    ReadinessChip(label = label, done = done)
                }
            }
        }
    }
}

@Composable
private fun VenueFormSection(
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun VenueLocationPicker(
    latitude: String,
    longitude: String,
    onCoordinatesChange: (Double, Double) -> Unit
) {
    val selectedLat = latitude.replace(',', '.').toDoubleOrNull()
    val selectedLng = longitude.replace(',', '.').toDoubleOrNull()
    val selectedPosition = remember(selectedLat, selectedLng) {
        if (selectedLat != null && selectedLat in -90.0..90.0 && selectedLng != null && selectedLng in -180.0..180.0) {
            LatLng(selectedLat, selectedLng)
        } else {
            null
        }
    }
    val fallbackPosition = remember { LatLng(41.0082, 28.9784) }
    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(selectedPosition) {
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLngZoom(selectedPosition ?: fallbackPosition, if (selectedPosition == null) 10f else 15f)
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    uiSettings = MapUiSettings(
                        compassEnabled = true,
                        zoomControlsEnabled = false,
                        myLocationButtonEnabled = false
                    ),
                    onMapClick = { point ->
                        onCoordinatesChange(point.latitude, point.longitude)
                    }
                ) {
                    selectedPosition?.let { point ->
                        Marker(
                            state = MarkerState(position = point),
                            title = "Seçilen mekan konumu",
                            snippet = "Haritaya dokunarak pini taşı"
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedPosition == null) "Haritadan bir nokta seç" else "Konum seçildi",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedPosition?.let {
                            "${String.format(java.util.Locale.US, "%.6f", it.latitude)}, ${String.format(java.util.Locale.US, "%.6f", it.longitude)}"
                        } ?: "Yakın saha araması ve harita görünümü için zorunlu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { onCoordinatesChange(fallbackPosition.latitude, fallbackPosition.longitude) }) {
                    Text("İstanbul")
                }
            }
        }
    }
}

@Composable
private fun ReadinessChip(label: String, done: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (done) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SlotOperationsCard(
    venues: List<VenueOwnerVenue>,
    selectedVenueId: String?,
    selectedDate: LocalDate,
    availableDates: List<LocalDate>,
    slots: List<VenueSlot>,
    slotStartHour: String,
    slotEndHour: String,
    slotPrice: String,
    onSelectVenue: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onSlotStartChange: (String) -> Unit,
    onSlotEndChange: (String) -> Unit,
    onSlotPriceChange: (String) -> Unit,
    onCreateSlot: () -> Unit,
    onCreateDailySchedule: () -> Unit,
    onCopyNextWeek: () -> Unit,
    onCreatePeakSlots: () -> Unit,
    onToggleSlot: (VenueSlot) -> Unit
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Slot Operasyonları", fontWeight = FontWeight.ExtraBold)
            Text(
                text = "Mekan seç, gün belirle ve slotları satışa aç veya kapat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
            )

            FlowLikeRow {
                venues.forEach { venue ->
                    val selected = venue.id == selectedVenueId
                    ReservationBadge(
                        label = venue.name,
                        tone = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.clickable { onSelectVenue(venue.id) }
                    )
                }
            }

            FlowLikeRow {
                availableDates.forEach { date ->
                    val selected = date == selectedDate
                    ReservationBadge(
                        label = date.format(DateTimeFormatter.ofPattern("dd MMM")),
                        tone = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.clickable { onSelectDate(date) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = slotStartHour,
                    onValueChange = onSlotStartChange,
                    label = { Text("Başlangıç") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = slotEndHour,
                    onValueChange = onSlotEndChange,
                    label = { Text("Bitiş") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = slotPrice,
                onValueChange = onSlotPriceChange,
                label = { Text("Ücret") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null) }
            )

            Button(
                onClick = onCreateSlot,
                enabled = selectedVenueId != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hızlı Slot Oluştur")
            }

            OutlinedButton(
                onClick = onCreateDailySchedule,
                enabled = selectedVenueId != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Calisma Saatlerinden Slotlari Olustur")
            }

            OutlinedButton(
                onClick = onCreatePeakSlots,
                enabled = selectedVenueId != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Akşam Paketini Oluştur (18-21)")
            }

            OutlinedButton(
                onClick = onCopyNextWeek,
                enabled = selectedVenueId != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Bu Haftayı Sonraki Haftaya Kopyala")
            }

            if (slots.isEmpty()) {
                Text(
                    text = "Seçili gün için slot bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                )
            } else {
                slots.forEach { slot ->
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                slot.isReserved -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                slot.isAvailable -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !slot.isReserved) { onToggleSlot(slot) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${slot.startTime} - ${slot.endTime}", fontWeight = FontWeight.Bold)
                                Text(
                                    text = when {
                                        slot.isReserved -> "Rezerve edilmiş"
                                        slot.isAvailable -> "Satışta"
                                        else -> "Kapalı"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${slot.price.toInt()} ₺", fontWeight = FontWeight.ExtraBold)
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(
                                    imageVector = when {
                                        slot.isReserved -> Icons.Default.CheckCircle
                                        slot.isAvailable -> Icons.Default.ToggleOn
                                        else -> Icons.Default.ToggleOff
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        slot.isReserved -> MaterialTheme.colorScheme.secondary
                                        slot.isAvailable -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowLikeRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        content()
    }
}

private fun buildUtcIso(date: LocalDate, hourText: String): String {
    val parts = hourText.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return date
        .atTime(hour, minute)
        .atZone(ZoneId.of("Europe/Istanbul"))
        .withZoneSameInstant(ZoneOffset.UTC)
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'"))
}

@Composable
private fun OwnerMetricCard(
    title: String,
    value: String,
    helper: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun InsightStrip(dashboard: VenueOwnerDashboard) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Doluluk içgörüsü",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Portföy genelinde doluluk oranı yaklaşık %${dashboard.averageOccupancyRate.toInt()}. ${dashboard.pendingPaymentCount} ödeme bekleyen rezervasyonun ve ${dashboard.upcomingReservationCount} yaklaşan rezervasyonun var.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun OwnerOperationsCenterCard(dashboard: VenueOwnerDashboard) {
    val proofBacklog = dashboard.venues.count { !it.hasOwnershipProof || !it.isVerified }
    val priorityLabel = when {
        dashboard.pendingPaymentCount > 0 -> "Tahsilat takibi"
        dashboard.todayReservationCount > 0 -> "Bugunun akisi"
        proofBacklog > 0 -> "Onay hazirligi"
        else -> "Dengeli operasyon"
    }
    val priorityHint = when {
        dashboard.pendingPaymentCount > 0 -> "${dashboard.pendingPaymentCount} rezervasyonda odeme aksiyonu bekliyor."
        dashboard.todayReservationCount > 0 -> "${dashboard.todayReservationCount} bugun baslayacak rezervasyon var."
        proofBacklog > 0 -> "$proofBacklog mekan kanit veya onay tamamlamali."
        else -> "Kritik bekleyen is yok; slot ve fiyatlari izlemeye devam et."
    }
    val alarms = buildList {
        if (dashboard.pendingPaymentCount > 0) add("Kalan odeme tahsilatlarini kontrol et")
        if (dashboard.todayReservationCount > 0) add("Bugunku giris ve saha hazirligini dogrula")
        if (proofBacklog > 0) add("Eksik kanit veya onay bekleyen mekanlari tamamla")
        if (dashboard.averageOccupancyRate < 30.0 && dashboard.activeSlotCount > 0) add("Dusuk doluluk icin fiyat veya kampanya dusun")
        if (dashboard.upcomingReservationCount == 0 && dashboard.venueCount > 0) add("Yaklasan rezervasyon yok; yeni slot ac")
    }.ifEmpty { listOf("Operasyon dengede; performans ve yorumlari izlemeye devam et") }

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Rezervasyon Operasyon Merkezi", fontWeight = FontWeight.ExtraBold)
                    Text(
                        priorityLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                priorityHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OperationPulseChip("Bugun", dashboard.todayReservationCount, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                OperationPulseChip("Yaklasan", dashboard.upcomingReservationCount, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                OperationPulseChip("Odeme", dashboard.pendingPaymentCount, MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OperationPulseChip("Onay", proofBacklog, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                OperationPulseChip("Doluluk", dashboard.averageOccupancyRate.toInt(), MaterialTheme.colorScheme.primary, Modifier.weight(1f), suffix = "%")
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Alarm Merkezi", fontWeight = FontWeight.Bold)
                alarms.take(3).forEach { alarm ->
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text(alarm, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationPulseChip(
    label: String,
    value: Int,
    tone: Color,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = tone.copy(alpha = 0.1f)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$value$suffix", color = tone, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = tone)
        }
    }
}

@Composable
private fun TopVenueHighlight(
    dashboard: VenueOwnerDashboard,
    onVenueClick: (String) -> Unit
) {
    val topVenue = dashboard.topVenue ?: return

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onVenueClick(topVenue.venueId) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Öne çıkan mekan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = topVenue.venueName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${topVenue.reservationCount} rezervasyon • ${topVenue.revenue.toInt()} ₺ gelir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                )
            }
        }
    }
}

@Composable
private fun RevenueTrendCard(dashboard: VenueOwnerDashboard) {
    val maxRevenue = dashboard.revenueTrend.maxOfOrNull { it.revenue }?.takeIf { it > 0 } ?: 1.0

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Son 7 Gün Gelir Trendi", fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Ödenen rezervasyonlara göre günlük tahsilat görünümü",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                dashboard.revenueTrend.forEach { point ->
                    val ratio = (point.revenue / maxRevenue).toFloat().coerceIn(0.08f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${point.revenue.toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((96 * ratio).dp)
                                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(point.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReservationStatusOverview(dashboard: VenueOwnerDashboard) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("Rezervasyon Durum Özeti", fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Hangi rezervasyonların aksiyon istediğini hızlıca gör.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusSummaryChip("Onaylı", dashboard.confirmedReservationCount, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatusSummaryChip("Bekliyor", dashboard.pendingPaymentCount, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                StatusSummaryChip("İptal", dashboard.cancelledReservationCount, MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
            if (dashboard.statusBreakdown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                dashboard.statusBreakdown.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.status, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.74f))
                        Text("${item.count}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VenuePerformanceCard(
    venue: VenueOwnerVenue,
    onClick: () -> Unit,
    onUploadProof: () -> Unit
) {
    val occupancyPercent = venue.occupancyRate.toInt()
    val quality = remember(venue) { calculateVenueQualityScore(venue) }
    val approvalLabel = venueApprovalLabel(venue.approvalStatus, venue.isActive)
    val approvalTone = when (approvalLabel) {
        "Yayında" -> MaterialTheme.colorScheme.primary
        "Onay bekliyor" -> MaterialTheme.colorScheme.tertiary
        "Taslak" -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(venue.name, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = venue.type,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = approvalTone.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = approvalLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = approvalTone
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            VenueApprovalTimeline(approvalLabel = approvalLabel, hasProof = venue.hasOwnershipProof)
            Spacer(modifier = Modifier.height(12.dp))
            VenueQualityScoreCard(quality = quality)
            if (!venue.isVerified) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = venueApprovalHint(venue),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f)
                )
                if (!venue.ownershipProofDocumentType.isNullOrBlank()) {
                    Text(
                        text = "Belge: ${venue.ownershipProofDocumentType}${venue.ownershipProofExpiresAt?.let { " • Geçerlilik: $it" }.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onUploadProof, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (venue.hasOwnershipProof) "Yeni Kanıt Yükle" else "Kanıt Yükle")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniStatChip(
                    icon = Icons.Default.CheckCircle,
                    label = "Dolu",
                    value = "${venue.reservedSlots}/${venue.totalSlots}",
                    modifier = Modifier.weight(1f)
                )
                MiniStatChip(
                    icon = Icons.Default.QueryStats,
                    label = "Doluluk",
                    value = "%$occupancyPercent",
                    modifier = Modifier.weight(1f)
                )
                MiniStatChip(
                    icon = Icons.Default.CreditCard,
                    label = "Saatlik",
                    value = "${venue.pricePerHour.toInt()} ₺",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniStatChip(
                    icon = Icons.Default.EventAvailable,
                    label = "Yaklaşan",
                    value = venue.upcomingReservationCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                MiniStatChip(
                    icon = Icons.Default.Payments,
                    label = "Bugün",
                    value = "${venue.todayRevenue.toInt()} ₺",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun VenueQualityScoreCard(quality: VenueQualityScore) {
    val tone = when {
        quality.score >= 85 -> MaterialTheme.colorScheme.primary
        quality.score >= 65 -> MaterialTheme.colorScheme.tertiary
        quality.score >= 45 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tone.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mekan Kalite Skoru", style = MaterialTheme.typography.labelMedium, color = tone, fontWeight = FontWeight.Bold)
                    Text(quality.label, fontWeight = FontWeight.ExtraBold)
                }
                Text("${quality.score}/100", style = MaterialTheme.typography.titleMedium, color = tone, fontWeight = FontWeight.ExtraBold)
            }
            LinearProgressIndicator(
                progress = { quality.score / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = tone,
                trackColor = tone.copy(alpha = 0.18f)
            )
            val helper = when {
                quality.missing.isNotEmpty() -> "Tamamla: ${quality.missing.joinToString(", ")}"
                quality.strengths.isNotEmpty() -> "Guclu alanlar: ${quality.strengths.joinToString(", ")}"
                else -> "Kalite sinyalleri takip ediliyor."
            }
            Text(helper, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f))
        }
    }
}

@Composable
private fun StatusSummaryChip(
    label: String,
    value: Int,
    tone: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = tone.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value.toString(), fontWeight = FontWeight.ExtraBold, color = tone)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tone)
        }
    }
}

@Composable
private fun RecentReservationCard(reservation: VenueOwnerReservation) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reservation.venueName,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${reservation.startTime} - ${reservation.endTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Text(
                    text = "${reservation.totalAmount.toInt()} ₺",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReservationBadge(label = reservation.status, tone = MaterialTheme.colorScheme.primary)
                ReservationBadge(label = reservation.paymentStatus, tone = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun VenueApprovalTimeline(approvalLabel: String, hasProof: Boolean) {
    val steps = listOf(
        "Bilgiler" to true,
        "Kanıt" to hasProof,
        "İnceleme" to (approvalLabel == "Onay bekliyor" || approvalLabel == "Yayında"),
        "Yayın" to (approvalLabel == "Yayında")
    )
    FlowLikeRow {
        steps.forEach { (label, done) ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (done) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
            )
        }
    }
}

@Composable
private fun ReservationBadge(label: String, tone: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = tone.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tone
        )
    }
}

@Composable
private fun OperationsCalendarCard(calendarDays: List<VenueOwnerCalendarDay>) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("Aylık Operasyon Takvimi", fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Rezervasyon yoğunluğu ve tahsilat durumu gün bazında özetlenir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (calendarDays.isEmpty()) {
                Text(
                    text = "Bu ay için takvim verisi bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                )
            } else {
                calendarDays.takeLast(7).forEach { day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(day.date, fontWeight = FontWeight.Bold)
                            Text(
                                "${day.reservationCount} rezervasyon • ${day.confirmedCount} onaylı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Text(
                            "${day.revenue.toInt()} ₺",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueOwnerOperationCard(
    reservation: VenueOwnerReservationOperation,
    onOpenDetail: () -> Unit,
    onCancelReservation: () -> Unit,
    onCollectRemainingPayment: () -> Unit,
    onCompleteReservation: () -> Unit,
    onMarkNoShow: () -> Unit,
    onManualRefund: () -> Unit
) {
    val allowedActions = remember(reservation) {
        ReservationOperationsPolicy.actions(reservation.toSharedModel()).filter { it.isAllowed }
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpenDetail() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(reservation.customerFullName, fontWeight = FontWeight.ExtraBold)
                    Text(
                        reservation.venueName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Text(
                    "${reservation.totalAmount.toInt()} ₺",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "${reservation.startTime} - ${reservation.endTime}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStatChip(
                    icon = Icons.Default.Payments,
                    label = "Kapora",
                    value = "${reservation.depositAmount.toInt()} ₺",
                    modifier = Modifier.weight(1f)
                )
                MiniStatChip(
                    icon = Icons.Default.CreditCard,
                    label = "Kalan",
                    value = "${reservation.remainingAmount.toInt()} ₺",
                    modifier = Modifier.weight(1f)
                )
                MiniStatChip(
                    icon = Icons.Default.WarningAmber,
                    label = "İade",
                    value = "${reservation.refundAmount.toInt()} ₺",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReservationBadge(
                    label = reservation.status,
                    tone = when (reservation.status) {
                        "Bekliyor" -> MaterialTheme.colorScheme.tertiary
                        "Onaylandı" -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                )
                ReservationBadge(label = reservation.paymentStatus, tone = MaterialTheme.colorScheme.secondary)
                if (reservation.isToday) {
                    ReservationBadge(label = "Bugün", tone = MaterialTheme.colorScheme.primary)
                } else if (reservation.isUpcoming) {
                    ReservationBadge(label = "Yaklaşan", tone = MaterialTheme.colorScheme.tertiary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = reservation.operationHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f)
            )
            if (reservation.isFullyPaid) {
                Spacer(modifier = Modifier.height(10.dp))
                ReservationBadge(label = "Tam ödeme alındı", tone = MaterialTheme.colorScheme.primary)
            }
            if (reservation.refundedAmount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                ReservationBadge(label = "${reservation.refundedAmount.toInt()} TL iade", tone = MaterialTheme.colorScheme.tertiary)
            }
            reservation.latestOperationType?.let { latestOperation ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Son islem: $latestOperation${reservation.latestOperationAt?.let { " - $it" } ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f)
                )
            }
            if (allowedActions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                OwnerReservationActionGrid(
                    actions = allowedActions,
                    onAction = { action ->
                        runOwnerReservationAction(
                            action = action,
                            onCancelReservation = onCancelReservation,
                            onCollectRemainingPayment = onCollectRemainingPayment,
                            onCompleteReservation = onCompleteReservation,
                            onMarkNoShow = onMarkNoShow,
                            onManualRefund = onManualRefund
                        )
                    }
                )
            }
            if (useLegacyOwnerOperationFallback() && (reservation.canCollectRemainingPayment || reservation.canComplete || reservation.canCancel || reservation.canMarkNoShow || reservation.canManualRefund)) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (reservation.canCollectRemainingPayment) {
                        Button(
                            onClick = onCollectRemainingPayment,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Kalanı Tahsil Et")
                        }
                    }
                    if (reservation.canComplete) {
                        Button(
                            onClick = onCompleteReservation,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Tamamlandı")
                        }
                    }
                }
            }
            if (useLegacyOwnerOperationFallback() && (reservation.canMarkNoShow || reservation.canManualRefund)) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (reservation.canMarkNoShow) {
                        OutlinedButton(
                            onClick = onMarkNoShow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("No-show")
                        }
                    }
                    if (reservation.canManualRefund) {
                        OutlinedButton(
                            onClick = onManualRefund,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Manuel Iade")
                        }
                    }
                }
            }
            if (useLegacyOwnerOperationFallback() && reservation.canCancel) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onCancelReservation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (reservation.refundAmount > 0) "İptal Et ve İadeyi İşle" else "Rezervasyonu İptal Et")
                }
            }
        }
    }
}

@Composable
private fun OwnerReservationActionGrid(
    actions: List<SharedReservationActionDecision>,
    onAction: (SharedReservationActionDecision) -> Unit
) {
    actions.chunked(2).forEach { rowActions ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rowActions.forEach { action ->
                val modifier = Modifier.weight(1f)
                if (action.isPrimary) {
                    Button(onClick = { onAction(action) }, modifier = modifier) {
                        Text(action.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    OutlinedButton(onClick = { onAction(action) }, modifier = modifier) {
                        Text(action.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (rowActions.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

private fun runOwnerReservationAction(
    action: SharedReservationActionDecision,
    onCancelReservation: () -> Unit,
    onCollectRemainingPayment: () -> Unit,
    onCompleteReservation: () -> Unit,
    onMarkNoShow: () -> Unit,
    onManualRefund: () -> Unit
) {
    when (action.action) {
        "collect_remaining" -> onCollectRemainingPayment()
        "complete" -> onCompleteReservation()
        "no_show" -> onMarkNoShow()
        "refund" -> onManualRefund()
        "cancel" -> onCancelReservation()
    }
}

private fun useLegacyOwnerOperationFallback(): Boolean = false

@Composable
private fun EmptyOwnerState(
    title: String,
    description: String
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(title, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold
    )
}
