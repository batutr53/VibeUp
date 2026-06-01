package com.example.presentation.screens.motor_ride

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.CreateMotorRideDetail
import com.example.domain.model.Event
import com.example.domain.model.RestStop
import com.example.presentation.components.AppEventDateField
import com.example.presentation.components.AppIntegerField
import com.example.presentation.components.AppPrimaryButton
import com.example.presentation.components.AppSecondaryButton
import com.example.presentation.components.AppTextField
import com.example.presentation.components.AppTimeField
import com.example.presentation.components.StepProgressHeader
import com.example.presentation.components.appFormWidth
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.responsiveScreenPadding
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.launch

private enum class RoutePointMode { Start, End, RestStop }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMotorRideScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onSuccessNav: (String) -> Unit,
    onOpenPremium: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val scope = rememberCoroutineScope()
    var accessChecked by remember { mutableStateOf(false) }
    var hasRouteAccess by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadRouteEventAccess { result ->
            accessChecked = true
            result.onSuccess { hasRouteAccess = it.canCreateMapRoute }
                .onFailure { hasRouteAccess = false }
            if (!hasRouteAccess) {
                Toast.makeText(
                    context,
                    "Harita ve rota etkinliği için premium veya kulüp erişimi gerekir.",
                    Toast.LENGTH_LONG
                ).show()
                onBackClick()
            }
        }
    }

    if (!accessChecked || !hasRouteAccess) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var currentStep by remember { mutableIntStateOf(1) }
    var isSubmitting by remember { mutableStateOf(false) }

    var rideType by remember { mutableStateOf("Gezi Sürüşü") }
    var rideFormat by remember { mutableStateOf("Grup Sürüşü") }
    var rideFocus by remember { mutableStateOf("Sosyal") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(3).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    var time by remember { mutableStateOf("09:00") }
    var city by remember { mutableStateOf("İstanbul") }
    var district by remember { mutableStateOf("Ataşehir") }
    var locationName by remember { mutableStateOf("") }
    var maxParticipants by remember { mutableStateOf("12") }
    var pricePerPerson by remember { mutableStateOf("0") }
    var requiresApproval by remember { mutableStateOf(true) }
    var level by remember { mutableStateOf("Orta") }

    var rulesMarkdown by remember { mutableStateOf("- Tek sıra dizilim\n- Sinyal kullanımı zorunlu\n- Mola sürelerine uyulacak") }
    var paceLevel by remember { mutableStateOf("Relaxed") }
    var formationRule by remember { mutableStateOf("SingleFile") }
    var requireFullLicense by remember { mutableStateOf(true) }
    var requireHelmetIntercom by remember { mutableStateOf(false) }
    var safetyBriefingRequired by remember { mutableStateOf(true) }

    var maxRiders by remember { mutableStateOf("10") }
    var maxTotalPeople by remember { mutableStateOf("15") }
    var maxPillionPerBike by remember { mutableStateOf("1") }
    var minGroupSizeToStart by remember { mutableStateOf("2") }
    var minEngineCc by remember { mutableStateOf("") }
    var maxEngineCc by remember { mutableStateOf("") }
    val selectedBikeTypes = remember { mutableStateListOf("Naked", "Sport", "Touring") }

    var startLat by remember { mutableStateOf(41.0082) }
    var startLng by remember { mutableStateOf(28.9784) }
    var startLabel by remember { mutableStateOf("Başlangıç") }
    var endLat by remember { mutableStateOf(41.0450) }
    var endLng by remember { mutableStateOf(29.0100) }
    var endLabel by remember { mutableStateOf("Bitiş") }
    val restStops = remember { mutableStateListOf<RestStop>() }
    var routePointMode by remember { mutableStateOf(RoutePointMode.Start) }
    var restStopName by remember { mutableStateOf("Mola") }
    var routePolyline by remember { mutableStateOf<String?>(null) }
    var routePoints by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var isRouteLoading by remember { mutableStateOf(false) }
    var totalDistanceKm by remember { mutableStateOf(0.0) }
    var estimatedDurationMinutes by remember { mutableStateOf(30) }

    val hasLocationPermission = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    var locationGranted by remember { mutableStateOf(hasLocationPermission) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        locationGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!locationGranted) {
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(startLat, startLng), 10f)
    }
    LaunchedEffect(startLat, startLng) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(startLat, startLng), 10f)
    }

    LaunchedEffect(startLat, startLng, endLat, endLng, restStops.size, restStops.map { it.latitude to it.longitude }) {
        isRouteLoading = true
        val fallbackDistance = calculateRouteDistanceKm(startLat, startLng, endLat, endLng, restStops)
        val route = RouteDirectionsHelper.fetchRoute(
            startLat = startLat,
            startLng = startLng,
            endLat = endLat,
            endLng = endLng,
            restStops = restStops.toList()
        )
        if (route != null) {
            routePolyline = route.encodedPolyline
            routePoints = route.points
            totalDistanceKm = route.distanceKm
            estimatedDurationMinutes = route.durationMinutes
        } else {
            routePolyline = null
            routePoints = emptyList()
            totalDistanceKm = fallbackDistance
            estimatedDurationMinutes = ((fallbackDistance / 60.0) * 60).toInt().coerceAtLeast(30)
        }
        isRouteLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Motor Sürüşü Oluştur", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .navigationBarsPadding()
                .appFormWidth()
                .padding(responsiveScreenPadding())
        ) {
            StepProgressHeader(currentStep = currentStep, totalSteps = 6, modifier = Modifier.padding(vertical = 12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (currentStep) {
                    1 -> {
                        Text("Adım 1: Sürüş Türü", fontWeight = FontWeight.Bold)
                        Text("Önce sürüşün karakterini seç. Sonraki adımlarda etkinlik bilgileri, güvenlik, rota ve katılımcı kuralları gelecek.", style = MaterialTheme.typography.bodySmall)

                        Text("Etkinlik türü", fontWeight = FontWeight.SemiBold)
                        listOf(
                            "Gezi Sürüşü" to "Manzara, rota ve mola odaklı sosyal sürüş.",
                            "Antrenman Sürüşü" to "Tempo, formasyon ve sürüş disiplini daha belirgin.",
                            "Buluşma Sürüşü" to "Kısa rota veya ortak buluşma noktasına toplu geçiş."
                        ).forEach { (type, helper) ->
                            FilterChip(
                                selected = rideType == type,
                                onClick = { rideType = type },
                                label = {
                                    Column {
                                        Text(type, fontWeight = FontWeight.SemiBold)
                                        Text(helper, style = MaterialTheme.typography.bodySmall)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Text("Sürüş formatı", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Grup Sürüşü", "Kulüp Sürüşü", "Açık Davet").forEach { format ->
                                FilterChip(selected = rideFormat == format, onClick = { rideFormat = format }, label = { Text(format) })
                            }
                        }

                        Text("Odak", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Sosyal", "Rota", "Güvenlik").forEach { focus ->
                                FilterChip(selected = rideFocus == focus, onClick = { rideFocus = focus }, label = { Text(focus) })
                            }
                        }
                    }
                    2 -> {
                        Text("Adım 2: Etkinlik Bilgileri", fontWeight = FontWeight.Bold)
                        AppTextField(value = title, onValueChange = { title = it }, label = "Başlık", maxLength = 80)
                        AppTextField(value = description, onValueChange = { description = it }, label = "Açıklama", singleLine = false, maxLength = 500)
                        AppEventDateField(value = date, onValueChange = { date = it }, label = "Tarih")
                        AppTimeField(value = time, onValueChange = { time = it }, label = "Saat")
                        AppTextField(value = city, onValueChange = { city = it }, label = "İl")
                        AppTextField(value = district, onValueChange = { district = it }, label = "İlçe")
                        AppTextField(value = locationName, onValueChange = { locationName = it }, label = "Buluşma Noktası")
                    }
                    3 -> {
                        Text("Adım 3: Kurallar ve Güvenlik", fontWeight = FontWeight.Bold)
                        AppTextField(value = rulesMarkdown, onValueChange = { rulesMarkdown = it }, label = "Kurallar (Markdown)", singleLine = false)
                        Text("Tempo", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Relaxed", "Moderate", "Fast").forEach { pace ->
                                FilterChip(selected = paceLevel == pace, onClick = { paceLevel = pace }, label = { Text(pace) })
                            }
                        }
                        Text("Dizilim", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("SingleFile", "Staggered", "Group").forEach { formation ->
                                FilterChip(selected = formationRule == formation, onClick = { formationRule = formation }, label = { Text(formation) })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = requireFullLicense, onCheckedChange = { requireFullLicense = it })
                            Text("Tam ehliyet zorunlu")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = requireHelmetIntercom, onCheckedChange = { requireHelmetIntercom = it })
                            Text("Interkom zorunlu")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = safetyBriefingRequired, onCheckedChange = { safetyBriefingRequired = it })
                            Text("Güvenlik brifingi zorunlu")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
                            Text("Katılım onaylı")
                        }
                    }
                    4 -> {
                        Text("Adım 4: Rota", fontWeight = FontWeight.Bold)
                        Text("Haritada nokta seçmek için mod değiştir, sonra haritaya dokun.", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = routePointMode == RoutePointMode.Start, onClick = { routePointMode = RoutePointMode.Start }, label = { Text("Başlangıç") })
                            FilterChip(selected = routePointMode == RoutePointMode.End, onClick = { routePointMode = RoutePointMode.End }, label = { Text("Bitiş") })
                            FilterChip(selected = routePointMode == RoutePointMode.RestStop, onClick = { routePointMode = RoutePointMode.RestStop }, label = { Text("Mola") })
                        }
                        if (routePointMode == RoutePointMode.RestStop) {
                            AppTextField(value = restStopName, onValueChange = { restStopName = it }, label = "Mola Adı")
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        ) {
                            GoogleMap(
                                modifier = Modifier.fillMaxSize(),
                                cameraPositionState = cameraPositionState,
                                properties = MapProperties(isMyLocationEnabled = locationGranted),
                                uiSettings = MapUiSettings(zoomControlsEnabled = false),
                                onMapClick = { latLng ->
                                    when (routePointMode) {
                                        RoutePointMode.Start -> {
                                            startLat = latLng.latitude
                                            startLng = latLng.longitude
                                        }
                                        RoutePointMode.End -> {
                                            endLat = latLng.latitude
                                            endLng = latLng.longitude
                                        }
                                        RoutePointMode.RestStop -> {
                                            restStops.add(
                                                RestStop(
                                                    orderIndex = restStops.size,
                                                    name = restStopName.ifBlank { "Mola ${restStops.size + 1}" },
                                                    latitude = latLng.latitude,
                                                    longitude = latLng.longitude
                                                )
                                            )
                                        }
                                    }
                                }
                            ) {
                                Marker(state = MarkerState(LatLng(startLat, startLng)), title = startLabel)
                                Marker(state = MarkerState(LatLng(endLat, endLng)), title = endLabel)
                                restStops.forEach { stop ->
                                    Marker(state = MarkerState(LatLng(stop.latitude, stop.longitude)), title = stop.name)
                                }
                                if (routePoints.isNotEmpty()) {
                                    Polyline(
                                        points = routePoints,
                                        color = MaterialTheme.colorScheme.primary,
                                        width = 8f
                                    )
                                }
                            }
                        }
                        AppTextField(value = startLabel, onValueChange = { startLabel = it }, label = "Başlangıç Etiketi")
                        AppTextField(value = endLabel, onValueChange = { endLabel = it }, label = "Bitiş Etiketi")
                        restStops.forEachIndexed { index, stop ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${index + 1}. ${stop.name}")
                                    IconButton(onClick = { restStops.removeAt(index) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Sil")
                                    }
                                }
                            }
                        }
                        Text("Tahmini mesafe: ${String.format("%.1f", totalDistanceKm)} km • ~$estimatedDurationMinutes dk${if (isRouteLoading) " (rota hesaplanıyor...)" else ""}")
                    }
                    5 -> {
                        Text("Adım 5: Katılımcı ve Motor Kuralları", fontWeight = FontWeight.Bold)
                        AppIntegerField(value = maxRiders, onValueChange = { maxRiders = it }, label = "Max Sürücü")
                        AppIntegerField(value = maxTotalPeople, onValueChange = { maxTotalPeople = it }, label = "Max Toplam Kişi")
                        AppIntegerField(value = maxPillionPerBike, onValueChange = { maxPillionPerBike = it }, label = "Motosiklet Başına Yolcu")
                        AppIntegerField(value = minGroupSizeToStart, onValueChange = { minGroupSizeToStart = it }, label = "Başlamak İçin Min Sürücü")
                        AppIntegerField(value = minEngineCc, onValueChange = { minEngineCc = it }, label = "Min CC (opsiyonel)")
                        AppIntegerField(value = maxEngineCc, onValueChange = { maxEngineCc = it }, label = "Max CC (opsiyonel)")
                        AppIntegerField(value = maxParticipants, onValueChange = { maxParticipants = it }, label = "Etkinlik Katılımcı Limiti")
                        AppIntegerField(value = pricePerPerson, onValueChange = { pricePerPerson = it }, label = "Fiyat (TL)")
                        Text("İzin Verilen Motor Tipleri", fontWeight = FontWeight.SemiBold)
                        val allTypes = listOf("Naked", "Sport", "Touring", "Adventure", "Cruiser", "Scooter", "Enduro")
                        allTypes.chunked(3).forEach { rowTypes ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowTypes.forEach { type ->
                                    FilterChip(
                                        selected = selectedBikeTypes.contains(type),
                                        onClick = {
                                            if (selectedBikeTypes.contains(type)) selectedBikeTypes.remove(type)
                                            else selectedBikeTypes.add(type)
                                        },
                                        label = { Text(type) }
                                    )
                                }
                            }
                        }
                    }
                    6 -> {
                        Text("Adım 6: Özet", fontWeight = FontWeight.Bold)
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(title, fontWeight = FontWeight.Bold)
                                Text("$rideType • $rideFormat • $rideFocus")
                                Text("$date $time • $city / $district")
                                Text("Rota: $startLabel → $endLabel (${String.format("%.1f", totalDistanceKm)} km)")
                                Text("Sürücü limiti: $maxRiders • CC: ${minEngineCc.ifBlank { "—" }} – ${maxEngineCc.ifBlank { "—" }}")
                                Text("Motor tipleri: ${selectedBikeTypes.joinToString()}")
                                Text("Molalar: ${restStops.size}")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep > 1) {
                    AppSecondaryButton(text = "Geri", onClick = { currentStep-- }, modifier = Modifier.weight(1f), fullWidth = false)
                }
                AppPrimaryButton(
                    text = if (currentStep < 6) "İleri" else if (isSubmitting) "Yayınlanıyor..." else "Yayınla",
                    enabled = !isSubmitting,
                    isLoading = isSubmitting && currentStep == 6,
                    modifier = Modifier.weight(1f),
                    fullWidth = false,
                    onClick = {
                        if (currentStep < 6) {
                            currentStep++
                            return@AppPrimaryButton
                        }
                        val user = currentUser ?: return@AppPrimaryButton
                        if (title.isBlank() || locationName.isBlank()) {
                            Toast.makeText(context, "Başlık ve buluşma noktası zorunlu.", Toast.LENGTH_SHORT).show()
                            return@AppPrimaryButton
                        }
                        if (selectedBikeTypes.isEmpty()) {
                            Toast.makeText(context, "En az bir motor tipi seçin.", Toast.LENGTH_SHORT).show()
                            return@AppPrimaryButton
                        }

                        val endHour = ((time.substringBefore(":").toIntOrNull() ?: 9) + (estimatedDurationMinutes / 60).coerceAtLeast(1)) % 24
                        val endTime = "${endHour.toString().padStart(2, '0')}:${time.substringAfter(":")}"
                        val motorDetail = CreateMotorRideDetail(
                            maxRiders = maxRiders.toIntOrNull() ?: 10,
                            maxTotalPeople = maxTotalPeople.toIntOrNull() ?: 15,
                            maxPillionPerBike = maxPillionPerBike.toIntOrNull() ?: 1,
                            minGroupSizeToStart = minGroupSizeToStart.toIntOrNull() ?: 2,
                            minEngineCc = minEngineCc.toIntOrNull(),
                            maxEngineCc = maxEngineCc.toIntOrNull(),
                            allowedBikeTypes = selectedBikeTypes.toList(),
                            paceLevel = paceLevel,
                            formationRule = formationRule,
                            requireFullLicense = requireFullLicense,
                            requireHelmetIntercom = requireHelmetIntercom,
                            safetyBriefingRequired = safetyBriefingRequired,
                            rulesMarkdown = rulesMarkdown,
                            startLatitude = startLat,
                            startLongitude = startLng,
                            startLabel = startLabel,
                            endLatitude = endLat,
                            endLongitude = endLng,
                            endLabel = endLabel,
                            routePolyline = routePolyline,
                            totalDistanceKm = totalDistanceKm,
                            estimatedDurationMinutes = estimatedDurationMinutes,
                            restStops = restStops.mapIndexed { index, stop -> stop.copy(orderIndex = index) }
                        )
                        val event = Event(
                            id = "",
                            title = title,
                            description = buildString {
                                append(description)
                                append("\n\nSürüş türü: ").append(rideType)
                                append("\nSürüş formatı: ").append(rideFormat)
                                append("\nOdak: ").append(rideFocus)
                            },
                            category = "Motor Sürüşü",
                            organizerId = user.id,
                            organizerName = user.fullName,
                            organizerRating = user.rating,
                            city = city,
                            district = district,
                            locationName = locationName,
                            latitude = startLat,
                            longitude = startLng,
                            startDate = "$date $time",
                            endDate = "$date $endTime",
                            maxParticipants = maxParticipants.toIntOrNull() ?: 12,
                            currentParticipants = 1,
                            pricePerPerson = pricePerPerson.toDoubleOrNull() ?: 0.0,
                            requiresApproval = requiresApproval,
                            level = level,
                            status = "Açık",
                            participantIds = listOf(user.id)
                        )
                        isSubmitting = true
                        viewModel.createNewEvent(event, motorDetail) { result ->
                            isSubmitting = false
                            result.fold(
                                onSuccess = { created ->
                                    Toast.makeText(context, "Motor sürüşü yayında!", Toast.LENGTH_LONG).show()
                                    viewModel.refreshAll()
                                    onSuccessNav(created.id)
                                },
                                onFailure = { error ->
                                    Toast.makeText(context, error.message ?: "Oluşturulamadı.", Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    }
                )
            }
        }
    }
}

private fun calculateRouteDistanceKm(
    startLat: Double,
    startLng: Double,
    endLat: Double,
    endLng: Double,
    restStops: List<RestStop>
): Double {
    val points = buildList {
        add(startLat to startLng)
        addAll(restStops.map { it.latitude to it.longitude })
        add(endLat to endLng)
    }
    var total = 0.0
    for (index in 0 until points.lastIndex) {
        total += haversineKm(points[index].first, points[index].second, points[index + 1].first, points[index + 1].second)
    }
    return total
}

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}
