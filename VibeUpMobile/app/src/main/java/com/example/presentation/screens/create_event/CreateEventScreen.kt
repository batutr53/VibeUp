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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Event
import com.example.domain.model.SportDetails
import com.example.presentation.components.*
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventScreen(
    viewModel: AppViewModel,
    onSuccessNav: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val venues by viewModel.venues.collectAsState()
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

    val categories = listOf("Futbol", "Voleybol", "Basketbol", "Tenis", "Masa Tenisi", "Sinema", "Kahve", "Date", "Yürüyüş")
    val isSportCategory = category in listOf("Futbol", "Voleybol", "Basketbol", "Tenis", "Masa Tenisi")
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
                .padding(24.dp)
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
                totalSteps = 5,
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
                    when (currentStep) {
                        // ADIM 1: SEÇİM KATEGORİSİ
                        1 -> {
                            Text("Adım 1: Kategori Seçimi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Etkinliğinin ana temasını seç, insanları buna göre davet edelim:", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            categories.forEach { cat ->
                                val isChosen = category == cat
                                val color = getCategoryColor(cat)
                                OutlinedCard(
                                    onClick = { category = cat },
                                    border = BorderStroke(
                                        width = if (isChosen) 2.dp else 1.dp,
                                        color = if (isChosen) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = if (isChosen) color.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.15f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CategoryIcon(category = cat, tint = color, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(text = cat, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.weight(1f))
                                        if (isChosen) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = color)
                                        }
                                    }
                                }
                            }
                        }

                        // ADIM 2: DETAY BAŞLILARI SIFIRLAMA
                        2 -> {
                            Text("Adım 2: Başlık ve Açıklama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            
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
                        3 -> {
                            Text("Adım 3: Tarih, Saat ve Konum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    AppTextField(
                                        value = date,
                                        onValueChange = { 
                                            date = it
                                            if (dateError != null) dateError = null
                                        },
                                        placeholder = "22.05.2026",
                                        label = "Tarih",
                                        errorText = dateError,
                                        leadingIcon = Icons.Default.DateRange
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    AppTextField(
                                        value = time,
                                        onValueChange = { 
                                            time = it
                                            if (timeError != null) timeError = null
                                        },
                                        placeholder = "20:00",
                                        label = "Saat",
                                        errorText = timeError,
                                        leadingIcon = Icons.Default.Schedule
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    AppTextField(
                                        value = city,
                                        onValueChange = { city = it },
                                        label = "İl"
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    AppTextField(
                                        value = district,
                                        onValueChange = { district = it },
                                        label = "İlçe"
                                    )
                                }
                            }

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
                        4 -> {
                            Text("Adım 4: Katılım Şartları", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    AppTextField(
                                        value = maxParticipants,
                                        onValueChange = { 
                                            // Numeric constraints check on typing
                                            maxParticipants = it.filter { c -> c.isDigit() }
                                            if (maxParticipantsError != null) maxParticipantsError = null
                                        },
                                        label = "Kişi Limiti",
                                        errorText = maxParticipantsError,
                                        keyboardType = KeyboardType.Number,
                                        maxLength = 3,
                                        leadingIcon = Icons.Default.Group
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    AppTextField(
                                        value = pricePerPerson,
                                        onValueChange = { 
                                            pricePerPerson = it.filter { c -> c.isDigit() || c == '.' }
                                            if (priceError != null) priceError = null
                                        },
                                        label = "Fiyat (TL)",
                                        placeholder = "0 (Ücretsiz)",
                                        errorText = priceError,
                                        keyboardType = KeyboardType.Decimal,
                                        maxLength = 10,
                                        leadingIcon = Icons.Default.Payments
                                    )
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
                                    Text("Katılmak isteyenler önce sizden onay alır.", fontSize = 12.sp, color = Color.Gray)
                                }
                            }

                            // Dinamik Futbol Alanları
                            if (isSportCategory) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Spor Etkinliği Özellikleri", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(modifier = Modifier.weight(1f)) {
                                                AppTextField(
                                                    value = matchType,
                                                    onValueChange = { matchType = it },
                                                    label = "Maç Türü (7v7, 6v6)"
                                                )
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                AppTextField(
                                                    value = missingPlayers,
                                                    onValueChange = { missingPlayers = it.filter { c -> c.isDigit() } },
                                                    label = "Eksik Oyuncu",
                                                    keyboardType = KeyboardType.Number,
                                                    maxLength = 2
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
                                                    shape = RoundedCornerShape(14.dp),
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
                                    shape = RoundedCornerShape(16.dp),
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
                                                Text("Toplu arkadaş edinme buluşması.", fontSize = 12.sp, color = Color.Gray)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ADIM 5: GÖZDEN GEÇİRME VE PAYLAŞMA
                        5 -> {
                            Text("Adım 5: Gözden Geçir & Paylaş", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                            OutlinedCard(
                                onClick = { coverPicker.launch("image/*") },
                                shape = RoundedCornerShape(18.dp),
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
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        Text(if (pricePerPerson.toDoubleOrNull() == 0.0 || pricePerPerson.isBlank()) "Ücretsiz" else "$pricePerPerson ₺")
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentStep > 1) {
                    AppSecondaryButton(
                        text = "Geri",
                        onClick = { currentStep-- },
                        modifier = Modifier.width(120.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.width(120.dp))
                }

                AppPrimaryButton(
                    text = if (currentStep == 5) "Yayına Al" else "İlerle",
                    isLoading = isSubmitting,
                    enabled = !isSubmitting,
                    onClick = {
                        if (currentStep < 5) {
                            when (currentStep) {
                                1 -> {
                                    if (category.isBlank()) {
                                        Toast.makeText(context, "Lütfen bir kategori seçin.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        currentStep++
                                    }
                                }
                                2 -> {
                                    val titleRes = com.example.domain.validation.TitleValidator.validate(title)
                                    val descRes = com.example.domain.validation.DescriptionValidator.validate(description)
                                    
                                    titleError = titleRes.errorMessage
                                    descriptionError = descRes.errorMessage

                                    if (titleRes.isValid && descRes.isValid) {
                                        currentStep++
                                    }
                                }
                                3 -> {
                                    val dateTimeRes = com.example.domain.validation.DateTimeValidator.validateDates("$date $time", "")
                                    val locRes = com.example.domain.validation.LocationValidator.validate(city, district, locationName)

                                    dateError = if (!dateTimeRes.isValid) dateTimeRes.errorMessage else null
                                    timeError = null
                                    locationError = locRes.errorMessage

                                    if (dateTimeRes.isValid && locRes.isValid) {
                                        currentStep++
                                    }
                                }
                                4 -> {
                                    val pcRes = com.example.domain.validation.ParticipantCountValidator.validate(maxParticipants)
                                    val prRes = com.example.domain.validation.PriceValidator.validate(pricePerPerson)

                                    maxParticipantsError = pcRes.errorMessage
                                    priceError = prRes.errorMessage

                                    if (pcRes.isValid && prRes.isValid) {
                                        currentStep++
                                    }
                                }
                                else -> currentStep++
                            }
                        } else {
                            // Yayına Al! Submit action with calculations
                            val finalPrice = pricePerPerson.toDoubleOrNull() ?: 0.0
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
                                        val errorMsg = error.message ?: "Beklenmeyen bir hata oluştu."
                                        android.util.Log.e("VibeUpApi", "Failed to create event: $errorMsg", error)
                                        Toast.makeText(context, "Hata: $errorMsg", Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }
                    },
                    modifier = Modifier.width(140.dp)
                )
            }
        }
    }
}
