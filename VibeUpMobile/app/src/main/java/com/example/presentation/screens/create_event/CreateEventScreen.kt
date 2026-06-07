package com.example.presentation.screens.create_event

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.api.entitlementInt
import com.example.domain.model.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.PaywallInfo
import com.example.domain.model.PremiumSummary
import com.example.domain.model.RouteEventAccess
import com.example.domain.model.SportDetails
import com.example.presentation.components.*
import com.example.presentation.screens.premium.PaywallBottomSheet
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.responsiveScreenPadding
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventScreen(
    viewModel: AppViewModel,
    onSuccessNav: () -> Unit,
    onOpenPremium: () -> Unit = {},
    onNavigateToMotorRide: () -> Unit = {},
    onNavigateToFootActivity: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val venues by viewModel.venues.collectAsState()
    val clubs by viewModel.clubs.collectAsState()
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableStateOf(1) }

    // Form inputs state
    var category by remember { mutableStateOf("Futbol") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(3).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    var time by remember { mutableStateOf("20:00") }
    var city by remember { mutableStateOf("İstanbul") }
    var district by remember { mutableStateOf("Ataşehir") }
    var locationName by remember { mutableStateOf("") }
    
    // Numeric standard limits & validation inputs
    var maxParticipants by remember { mutableStateOf("12") }
    var pricePerPerson by remember { mutableStateOf("100") }
    var requiresApproval by remember { mutableStateOf(false) }
    var level by remember { mutableStateOf("Orta") }

    // Dynamic Football fields
    var matchType by remember { mutableStateOf("7v7") }
    var missingPlayers by remember { mutableStateOf("3") }
    var selectedPitchId by remember { mutableStateOf("") }
    var selectedSlotId by remember { mutableStateOf("") }
    var selectedSlotEndTime by remember { mutableStateOf("") }
    var selectedVenueDetail by remember { mutableStateOf<com.example.domain.model.Venue?>(null) }
    var selectedClubId by remember { mutableStateOf<String?>(null) }
    var repeatWeeks by remember { mutableStateOf(0) }

    // Dynamic Coffee/Cinema/Date fields
    var venueNameSec by remember { mutableStateOf("") }
    var isGroupEvent by remember { mutableStateOf(true) }

    // Validation localized error states
    var titleError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }
    var maxParticipantsError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var selectedCoverBytes by remember { mutableStateOf<ByteArray?>(null) }
    var selectedCoverFileName by remember { mutableStateOf<String?>(null) }
    var premiumSummary by remember { mutableStateOf<PremiumSummary?>(null) }
    var routeAccess by remember { mutableStateOf<RouteEventAccess?>(null) }
    var routeCreationMode by remember { mutableStateOf<String?>(null) }
    var showPaywall by remember { mutableStateOf(false) }
    var activePaywall by remember { mutableStateOf<PaywallInfo?>(null) }
    val lastPaywall by viewModel.lastPaywall.collectAsState()
    val apiCategories by viewModel.categories.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun refreshPremiumAccess() {
        viewModel.loadPremiumSummary { result ->
            result.onSuccess { premiumSummary = it }
        }
        viewModel.loadRouteEventAccess { result ->
            result.onSuccess { routeAccess = it }
        }
    }

    LaunchedEffect(Unit) {
        refreshPremiumAccess()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPremiumAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val maxParticipantLimit = remember(premiumSummary) {
        premiumSummary?.entitlements?.entitlementInt("event.max_participants", default = 20) ?: 20
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val contentResolver = context.contentResolver
            val bytes = withContext(Dispatchers.IO) {
                contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                Toast.makeText(context, "Görsel okunamadı.", Toast.LENGTH_SHORT).show()
                return@launch
            }

            selectedCoverBytes = bytes
            selectedCoverFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "event-cover.jpg"
        }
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
                EventCategory("", "Masa Tenisi", "masa-tenisi", "Sport", "table_restaurant"),
                EventCategory("", "Sinema", "sinema", "Entertainment", "movie"),
                EventCategory("", "Kahve", "kahve", "Social", "local_cafe"),
                EventCategory("", "Date", "date", "Dating", "favorite"),
                EventCategory("", "Yürüyüş", "yuruyus", "Sport", "directions_walk"),
                EventCategory("", "Koşu", "kosu", "Sport", "directions_run")
            )
        }
    }
    val selectedCategoryMeta = remember(category, categories) { categories.find { it.name == category } }
    val isMotorCategory = remember(category, selectedCategoryMeta) {
        category.contains("motor", ignoreCase = true) ||
            selectedCategoryMeta?.slug?.contains("motor", ignoreCase = true) == true
    }
    val isFootCategory = remember(category, selectedCategoryMeta) {
        category.contains("yürüyüş", ignoreCase = true) ||
            category.contains("yuruyus", ignoreCase = true) ||
            category.contains("koşu", ignoreCase = true) ||
            category.contains("kosu", ignoreCase = true) ||
            selectedCategoryMeta?.slug?.let { it == "yuruyus" || it == "kosu" } == true
    }

    LaunchedEffect(category, isMotorCategory, isFootCategory, routeAccess) {
        if (!isMotorCategory && !isFootCategory) {
            routeCreationMode = null
        } else if (routeAccess?.canCreateMapRoute != true) {
            routeCreationMode = "standard"
        }
    }

    val isSportCategory = selectedCategoryMeta?.type.equals("Sport", ignoreCase = true) ||
        category in listOf("Futbol", "Voleybol", "Basketbol", "Tenis", "Masa Tenisi")
    val sportVenues = venues.filter { venue ->
        val type = venue.type.lowercase()
        when (category) {
            "Futbol" -> type.contains("saha") || type.contains("futbol")
            "Voleybol" -> type.contains("voleybol") || type.contains("salon")
            "Basketbol" -> type.contains("basketbol") || type.contains("salon")
            "Tenis", "Masa Tenisi" -> type.contains("tenis") || type.contains("kort")
            else -> true
        }
    }
    val hasRouteTypeStep = isMotorCategory || isFootCategory
    val titleStep = if (hasRouteTypeStep) 3 else 2
    val scheduleStep = if (hasRouteTypeStep) 4 else 3
    val participationStep = if (hasRouteTypeStep) 5 else 4
    val reviewStep = if (hasRouteTypeStep) 6 else 5
    val totalSteps = if (hasRouteTypeStep) 6 else 5

    LaunchedEffect(Unit) {
        viewModel.refreshAll()
    }

    LaunchedEffect(selectedPitchId) {
        selectedVenueDetail = if (selectedPitchId.isBlank()) null else viewModel.getVenueDetail(selectedPitchId)
        selectedSlotId = ""
        selectedSlotEndTime = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .align(Alignment.TopCenter)
                .appFormWidth()
                .padding(responsiveScreenPadding())
        ) {
            // Elegant Top Header with back functionality simulated or step title
            Text(
                text = "Etkinlik Oluştur",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.statusBarsPadding()
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Step Indicator Header utilizing the unified StepProgressHeader
            StepProgressHeader(
                currentStep = currentStep,
                totalSteps = totalSteps,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Central scrollable wizard step content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when {
                        // ADIM 1: SEÇİM KATEGORİSİ
                        currentStep == 1 -> {
                            Text("Adım 1: Kategori Seçimi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Etkinliğinin ana temasını seç, insanları buna göre davet edelim:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            categories.forEach { cat ->
                                val isChosen = category == cat.name
                                val color = getCategoryColor(cat.name)
                                val onColor = getCategoryOnColor(cat.name)
                                OutlinedCard(
                                    onClick = { category = cat.name },
                                    border = BorderStroke(
                                        width = if (isChosen) 2.dp else 1.dp,
                                        color = if (isChosen) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = if (isChosen) color.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp).background(color, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CategoryIcon(category = cat.name, iconName = cat.iconName, tint = onColor, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isChosen) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = color)
                                        }
                                    }
                                }
                            }
                        }

                        currentStep == 2 && hasRouteTypeStep -> {
                            val activityLabel = if (isMotorCategory) "motor sürüşü" else "yürüyüş/koşu"
                            Text(
                                "Adım 2: Etkinlik Türü",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "$activityLabel için standart etkinlik veya harita/rota planlı oturum seçebilirsin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (routeAccess?.canCreateMapRoute == true) {
                                val mapSelected = routeCreationMode == "map"
                                val standardSelected = routeCreationMode == "standard"
                                OutlinedCard(
                                    onClick = { routeCreationMode = "map" },
                                    border = BorderStroke(
                                        width = if (mapSelected) 2.dp else 1.dp,
                                        color = if (mapSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Harita & Rota", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Başlangıç-bitiş, dinlenme noktaları, canlı takip, grup chat ve rozetler.",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        when (routeAccess?.accessSource) {
                                            "premium" -> Text("Premium erişimin aktif.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                            "club_owner" -> Text("Kulüp sahibi erişimin var.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                            "club_member" -> Text("Kulüp üyesi erişimin var.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                OutlinedCard(
                                    onClick = { routeCreationMode = "standard" },
                                    border = BorderStroke(
                                        width = if (standardSelected) 2.dp else 1.dp,
                                        color = if (standardSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Standart etkinlik", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Klasik buluşma: tarih, konum ve katılım bilgileri. Harita rotası olmadan devam eder.",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                OutlinedCard(
                                    onClick = { routeCreationMode = "standard" },
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Standart etkinlik", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Şu an harita/rota özellikleri kapalı. Tarih, konum ve katılım bilgileriyle devam edebilirsin.",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Premium, kulüp sahibi veya kulüp üyesi hesaplarla rota planlama, dinlenme noktaları, canlı takip ve rozetler açılır.",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        AppSecondaryButton(
                                            text = "Premium planları gör",
                                            onClick = {
                                                routeAccess?.paywall?.let {
                                                    activePaywall = it
                                                    showPaywall = true
                                                } ?: onOpenPremium()
                                            },
                                            fullWidth = true
                                        )
                                    }
                                }
                            }
                        }

                        // ADIM 2: DETAY BAŞLILARI SIFIRLAMA
                        currentStep == titleStep -> {
                            Text("Adım $titleStep: Başlık ve Açıklama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            
                            AppTextField(
                                value = title,
                                onValueChange = { 
                                    title = it
                                    if (titleError != null) titleError = null
                                },
                                label = "Etkinlik Başlığı",
                                placeholder = "Örn: Kadıköy Karma Voleybol Maçı",
                                errorText = titleError,
                                maxLength = 80,
                                leadingIcon = Icons.Default.Edit,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            AppTextField(
                                value = description,
                                onValueChange = { 
                                    description = it
                                    if (descriptionError != null) descriptionError = null
                                },
                                label = "Etkinlik Açıklaması",
                                placeholder = "Saat kaçta nerede buluşacaksınız? Kimler gelmeli? Maç sonu planı ne? Yaz...",
                                errorText = descriptionError,
                                maxLength = 500,
                                singleLine = false,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        // ADIM 3: ADRES VE DETAYLAR
                        currentStep == scheduleStep -> {
                            Text("Adım $scheduleStep: Tarih, Saat ve Konum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            
                            AppAdaptiveFieldRow(
                                first = {
                                    AppEventDateField(
                                        value = date,
                                        onValueChange = {
                                            date = it
                                            if (dateError != null) dateError = null
                                        },
                                        label = "Tarih",
                                        errorText = dateError
                                    )
                                },
                                second = {
                                    AppTimeField(
                                        value = time,
                                        onValueChange = {
                                            time = it
                                            if (timeError != null) timeError = null
                                        },
                                        label = "Saat",
                                        errorText = timeError
                                    )
                                }
                            )

                            AppAdaptiveFieldRow(
                                first = {
                                    AppTextField(
                                        value = city,
                                        onValueChange = { city = it },
                                        label = "İl"
                                    )
                                },
                                second = {
                                    AppTextField(
                                        value = district,
                                        onValueChange = { district = it },
                                        label = "İlçe"
                                    )
                                }
                            )

                            AppTextField(
                                value = locationName,
                                onValueChange = { 
                                    locationName = it
                                    if (locationError != null) locationError = null
                                },
                                label = "Mekan / Konum Adı",
                                placeholder = "Örn: Moda Sahil Açık Alan",
                                errorText = locationError,
                                leadingIcon = Icons.Default.Place,
                                maxLength = 100
                            )
                        }

                        // ADIM 4: FİYAT VE KAPASİTE KOŞULLARI
                        currentStep == participationStep -> {
                            Text("Adım $participationStep: Katılım Şartları", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            
                            AppAdaptiveFieldRow(
                                first = {
                                    AppIntegerField(
                                        value = maxParticipants,
                                        onValueChange = {
                                            maxParticipants = it
                                            if (maxParticipantsError != null) maxParticipantsError = null
                                        },
                                        label = "Kişi Limiti",
                                        errorText = maxParticipantsError,
                                        maxDigits = 3,
                                        leadingIcon = Icons.Default.Group
                                    )
                                },
                                second = {
                                    AppPriceField(
                                        value = pricePerPerson,
                                        onValueChange = {
                                            pricePerPerson = it
                                            if (priceError != null) priceError = null
                                        },
                                        label = "Fiyat (TL)",
                                        placeholder = "0 (Ücretsiz)",
                                        errorText = priceError
                                    )
                                }
                            )

                            Text(
                                text = "Plan limitin: en fazla $maxParticipantLimit katılımcı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val enteredCapacity = maxParticipants.toIntOrNull() ?: 0
                            if (enteredCapacity > maxParticipantLimit) {
                                Text(
                                    text = "Organizer Pro ile 250 katılımcıya kadar çıkarabilirsin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                TextButton(onClick = onOpenPremium) {
                                    Text("Organizer Pro'ya geç")
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Katılım Onaylı Olsun", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Katılmak isteyenler önce sizden onay alır.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            val manageableClubs = clubs.filter {
                                it.ownerUserId == currentUser?.id || it.currentUserMembershipRole.equals("Moderator", ignoreCase = true)
                            }
                            if (manageableClubs.isNotEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.05f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Kulup Etkinligi", fontWeight = FontWeight.Bold)
                                        Text("Etkinligi bir kulube baglayabilir veya genel etkinlik olarak birakabilirsin.", style = MaterialTheme.typography.bodySmall)
                                        FilterChip(
                                            selected = selectedClubId == null,
                                            onClick = { selectedClubId = null },
                                            label = { Text("Genel etkinlik") }
                                        )
                                        manageableClubs.forEach { club ->
                                            FilterChip(
                                                selected = selectedClubId == club.id,
                                                onClick = { selectedClubId = club.id },
                                                label = { Text(club.name) }
                                            )
                                        }
                                    }
                                }
                            }
                            if (selectedClubId != null) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Tekrarlayan Etkinlik", fontWeight = FontWeight.Bold)
                                        Text("Ayni etkinligi haftalik olarak takvime ekle.", style = MaterialTheme.typography.bodySmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(0, 4, 8, 12).forEach { weeks ->
                                                FilterChip(
                                                    selected = repeatWeeks == weeks,
                                                    onClick = { repeatWeeks = weeks },
                                                    label = { Text(if (weeks == 0) "Tek sefer" else "$weeks hafta") }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Dinamik Futbol Alanları
                            if (isSportCategory) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Spor Etkinliği Özellikleri", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(modifier = Modifier.weight(1f)) {
                                                AppTextField(
                                                    value = matchType,
                                                    onValueChange = { matchType = it },
                                                    label = "Maç Türü (7v7, 6v6)"
                                                )
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                AppIntegerField(
                                                    value = missingPlayers,
                                                    onValueChange = { missingPlayers = it },
                                                    label = "Eksik Oyuncu",
                                                    maxDigits = 2
                                                )
                                            }
                                        }
                                        AppTextField(
                                            value = level,
                                            onValueChange = { level = it },
                                            placeholder = "Orta, Rekabetçi, Başlangıç",
                                            label = "Maç Seviyesi"
                                        )

                                        if (sportVenues.isNotEmpty()) {
                                            HorizontalDivider()
                                            Text("Saha Bağlantısı", fontWeight = FontWeight.Bold)
                                            Text(
                                                "Saha seçersen konum otomatik dolacak; slot seçersen etkinlik için rezervasyon da açılacak.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                            )

                                            sportVenues.take(6).forEach { venue ->
                                                val selected = selectedPitchId == venue.id
                                                OutlinedCard(
                                                    onClick = {
                                                        selectedPitchId = venue.id
                                                        locationName = venue.name
                                                        city = venue.city
                                                        district = venue.district
                                                    },
                                                    border = BorderStroke(
                                                        if (selected) 2.dp else 1.dp,
                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                    ),
                                                    colors = CardDefaults.outlinedCardColors(
                                                        containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                                                    ),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(venue.name, fontWeight = FontWeight.Bold)
                                                            Text("${venue.district}, ${venue.city} • ${venue.pricePerHour.toInt()} TL/saat", style = MaterialTheme.typography.bodySmall)
                                                        }
                                                        if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }

                                            selectedVenueDetail?.availableSlots?.filter { it.isAvailable && !it.isReserved }?.take(8)?.let { slots ->
                                                if (slots.isNotEmpty()) {
                                                    Text("Uygun Slot", fontWeight = FontWeight.Bold)
                                                    slots.chunked(2).forEach { rowSlots ->
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                            rowSlots.forEach { slot ->
                                                                val selected = selectedSlotId == slot.id
                                                                FilterChip(
                                                                    selected = selected,
                                                                    onClick = {
                                                                        selectedSlotId = slot.id
                                                                        selectedSlotEndTime = slot.endTime
                                                                        if (slot.date.isNotBlank()) date = slot.date
                                                                        time = slot.startTime
                                                                    },
                                                                    label = { Text("${slot.date.ifBlank { "Slot" }} ${slot.startTime}-${slot.endTime}") },
                                                                    leadingIcon = if (selected) {
                                                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                                                    } else null,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                            if (rowSlots.size == 1) Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Dinamik Sosyal Alanlar (Kahve/Sinema/Date...)
                            if (category == "Kahve" || category == "Sinema" || category == "Date") {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Sosyal Buluşma Bilgileri", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        AppTextField(
                                            value = venueNameSec,
                                            onValueChange = { venueNameSec = it },
                                            placeholder = "Örn: Starbucks Moda",
                                            label = "Bulunulacak Mekan"
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(checked = isGroupEvent, onCheckedChange = { isGroupEvent = it })
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text("Grup Sosyalleşmesi", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text("Toplu arkadaş edinme buluşması.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ADIM 5: GÖZDEN GEÇİRME VE PAYLAŞMA
                        currentStep == reviewStep -> {
                            Text("Adım $reviewStep: Gözden Geçir & Paylaş", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                            OutlinedCard(
                                onClick = { coverPicker.launch("image/*") },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Kapak Görseli", fontWeight = FontWeight.Bold)
                                        Text(
                                            text = selectedCoverFileName ?: "İsteğe bağlı görsel seç",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        )
                                    }
                                    TextButton(onClick = { coverPicker.launch("image/*") }) {
                                        Text(if (selectedCoverBytes == null) "Seç" else "Değiştir")
                                    }
                                }
                            }
                            
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(text = "Özet Bilgiler", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    HorizontalDivider()
                                    Row {
                                        Text("Kategori: ", fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
                                        Text(category)
                                    }
                                    Row {
                                        Text("Başlık: ", fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
                                        Text(title, fontWeight = FontWeight.Medium)
                                    }
                                    Row {
                                        Text("Açıklama: ", fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
                                        Text(description, maxLines = 2)
                                    }
                                    Row {
                                        Text("Zaman: ", fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
                                        Text("$date - $time")
                                    }
                                    Row {
                                        Text("Konum: ", fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
                                        Text("$locationName ($district, $city)")
                                    }
                                    Row {
                                        Text("Kişi Limiti: ", fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
                                        Text("$maxParticipants Kişi")
                                    }
                                    Row {
                                        Text("Bedel: ", fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
                                        Text(
                                            if (com.example.domain.validation.PriceInputFormatter.parseToDouble(pricePerPerson)?.let { it <= 0.0 } != false && pricePerPerson.isBlank()) "Ücretsiz"
                                            else "${com.example.domain.validation.PriceInputFormatter.parseToDouble(pricePerPerson) ?: pricePerPerson} ₺"
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                    .padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Etkinliğiniz yayınlandıktan sonra bölgenizdeki diğer kullanıcılar ile paylaşılacak ve katılım başlayacaktır.",
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Persistence actions buttons block at the very bottom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep > 1) {
                    AppSecondaryButton(
                        text = "Geri",
                        onClick = { currentStep-- },
                        fullWidth = false,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                AppPrimaryButton(
                    text = if (currentStep == reviewStep) "Yayına Al" else "İlerle",
                    isLoading = isSubmitting,
                    enabled = !isSubmitting,
                    fullWidth = false,
                    modifier = Modifier.weight(1.4f),
                    onClick = {
                        if (currentStep < reviewStep) {
                            when (currentStep) {
                                1 -> {
                                    if (category.isBlank()) {
                                        Toast.makeText(context, "Lütfen bir kategori seçin.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        currentStep++
                                    }
                                }
                                2 -> if (hasRouteTypeStep) {
                                    if (routeAccess?.canCreateMapRoute != true) {
                                        routeCreationMode = "standard"
                                    }
                                    when (routeCreationMode) {
                                        "map" -> {
                                            if (isMotorCategory) onNavigateToMotorRide() else onNavigateToFootActivity()
                                        }
                                        "standard" -> currentStep++
                                        else -> Toast.makeText(context, "Harita & rota veya standart etkinlik seç.", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    val titleRes = com.example.domain.validation.TitleValidator.validate(title)
                                    val descRes = com.example.domain.validation.DescriptionValidator.validate(description)

                                    titleError = titleRes.errorMessage
                                    descriptionError = descRes.errorMessage

                                    if (titleRes.isValid && descRes.isValid) {
                                        currentStep++
                                    }
                                }
                                titleStep -> {
                                    val titleRes = com.example.domain.validation.TitleValidator.validate(title)
                                    val descRes = com.example.domain.validation.DescriptionValidator.validate(description)

                                    titleError = titleRes.errorMessage
                                    descriptionError = descRes.errorMessage

                                    if (titleRes.isValid && descRes.isValid) {
                                        currentStep++
                                    }
                                }
                                scheduleStep -> {
                                    val dateTimeRes = com.example.domain.validation.DateTimeValidator.validateDates("$date $time", "")
                                    val locRes = com.example.domain.validation.LocationValidator.validate(city, district, locationName)

                                    dateError = if (!dateTimeRes.isValid) dateTimeRes.errorMessage else null
                                    timeError = null
                                    locationError = locRes.errorMessage

                                    if (dateTimeRes.isValid && locRes.isValid) {
                                        currentStep++
                                    }
                                }
                                participationStep -> {
                                    val pcRes = com.example.domain.validation.ParticipantCountValidator.validate(maxParticipants)
                                    val prRes = com.example.domain.validation.PriceValidator.validate(pricePerPerson)
                                    val entered = maxParticipants.toIntOrNull() ?: 0

                                    maxParticipantsError = when {
                                        !pcRes.isValid -> pcRes.errorMessage
                                        entered > maxParticipantLimit -> "Maksimum $maxParticipantLimit katılımcı seçebilirsin."
                                        else -> null
                                    }
                                    priceError = prRes.errorMessage

                                    if (pcRes.isValid && prRes.isValid) {
                                        currentStep++
                                    }
                                }
                                else -> currentStep++
                            }
                        } else {
                            // Yayına Al! Submit action with calculations
                            val finalPrice = com.example.domain.validation.PriceInputFormatter.parseToDouble(pricePerPerson) ?: 0.0
                            val limit = maxParticipants.toIntOrNull() ?: 12
                            
                            val user = currentUser ?: return@AppPrimaryButton
                            val hasSportDetails = isSportCategory
                            
                            // Autocompletes 1-2 hours offset based on selection
                            val suggestedEndHour = ((time.substringBefore(":").toIntOrNull() ?: 20) + 1) % 24
                            val suggestedEndMin = time.substringAfter(":").toIntOrNull() ?: 0
                            val formattedEndHour = suggestedEndHour.toString().padStart(2, '0')
                            val formattedEndMin = suggestedEndMin.toString().padStart(2, '0')
                            val finalEndTime = selectedSlotEndTime.ifBlank { "$formattedEndHour:$formattedEndMin" }
                            
                            val newEventObj = Event(
                                id = "",
                                clubId = selectedClubId,
                                repeatWeeks = repeatWeeks,
                                title = title,
                                description = description,
                                category = category,
                                organizerId = user.id,
                                organizerName = user.fullName,
                                organizerRating = user.rating,
                                city = city,
                                district = district,
                                locationName = locationName,
                                startDate = "$date $time",
                                endDate = "$date $finalEndTime",
                                maxParticipants = limit,
                                currentParticipants = 1,
                                pricePerPerson = finalPrice,
                                requiresApproval = requiresApproval,
                                level = level,
                                status = "Açık",
                                sportDetails = if (hasSportDetails) {
                                    SportDetails(
                                        matchType = matchType,
                                        missingPlayerCount = missingPlayers.toIntOrNull() ?: 3,
                                        skillLevel = level,
                                        venueId = selectedPitchId.ifBlank { null }
                                    )
                                } else null,
                                participantIds = listOf(user.id)
                            )

                            isSubmitting = true
                            viewModel.createNewEvent(newEventObj) { result ->
                                result.fold(
                                    onSuccess = { createdEvent ->
                                        val finishWithCover: () -> Unit = {
                                            val coverBytes = selectedCoverBytes
                                            val coverFileName = selectedCoverFileName
                                            if (coverBytes != null && coverFileName != null) {
                                                viewModel.updateEventCover(createdEvent.id, coverBytes, coverFileName) { coverResult ->
                                                    isSubmitting = false
                                                    coverResult.onFailure { error ->
                                                        Toast.makeText(
                                                            context,
                                                            "Etkinlik yayında, görsel yüklenemedi: ${error.message}",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }.onSuccess {
                                                        Toast.makeText(context, "Etkinlik başarıyla yayında!", Toast.LENGTH_LONG).show()
                                                    }
                                                    viewModel.refreshAll()
                                                    onSuccessNav()
                                                }
                                            } else {
                                                isSubmitting = false
                                                Toast.makeText(context, "Etkinlik başarıyla yayında!", Toast.LENGTH_LONG).show()
                                                viewModel.refreshAll()
                                                onSuccessNav()
                                            }
                                        }

                                        if (selectedPitchId.isNotBlank() && selectedSlotId.isNotBlank()) {
                                            viewModel.reserveVenueForEvent(selectedPitchId, selectedSlotId, createdEvent.id) { reservationResult ->
                                                reservationResult.onFailure { error ->
                                                    Toast.makeText(
                                                        context,
                                                        "Etkinlik yayında, saha rezervasyonu yapılamadı: ${error.message}",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                                finishWithCover()
                                            }
                                        } else {
                                            finishWithCover()
                                        }
                                    },
                                    onFailure = { error ->
                                        isSubmitting = false
                                        val paywall = lastPaywall
                                        if (paywall != null) {
                                            activePaywall = paywall
                                            showPaywall = true
                                        } else {
                                            val errorMsg = error.message ?: "Beklenmeyen bir hata oluştu."
                                            android.util.Log.e("VibeUpApi", "Failed to create event: $errorMsg", error)
                                            Toast.makeText(context, "Hata: $errorMsg", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    if (showPaywall && activePaywall != null) {
        ModalBottomSheet(
            onDismissRequest = {
                showPaywall = false
                viewModel.clearPaywall()
            }
        ) {
            PaywallBottomSheet(
                paywall = activePaywall!!,
                onUpgrade = {
                    showPaywall = false
                    viewModel.clearPaywall()
                    onOpenPremium()
                },
                onDismiss = {
                    showPaywall = false
                    viewModel.clearPaywall()
                }
            )
        }
    }
}
