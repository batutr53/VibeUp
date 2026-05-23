package com.example.presentation.screens.discover

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.example.domain.model.Event
import com.example.presentation.components.AppSearchBar
import com.example.presentation.components.CategoryIcon
import com.example.presentation.components.EmptyState
import com.example.presentation.components.FilterChipRow
import com.example.presentation.components.SectionHeader
import com.example.presentation.components.getCategoryColor
import com.example.presentation.viewmodel.AppViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    viewModel: AppViewModel,
    preselectedCategory: String? = null,
    onEventClick: (String) -> Unit
) {
    val context = LocalContext.current
    val events by viewModel.events.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterChip by remember { mutableStateOf(preselectedCategory ?: "Hepsi") }
    var showMap by remember { mutableStateOf(false) }
    var hasLocationPermission by remember { mutableStateOf(hasAnyLocationPermission(context)) }
    var userLocation by remember { mutableStateOf<LatLng?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) {
            loadNearbyContent(context, viewModel) { location ->
                userLocation = location
            }
        }
    }

    val filterChips = listOf(
        "Hepsi",
        "Bugün",
        "Hafta sonu",
        "Futbol",
        "Basketbol",
        "Kahve",
        "Voleybol",
        "Sinema",
        "Tenis",
        "Yürüyüş",
        "Ücretsiz"
    )

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            loadNearbyContent(context, viewModel) { location ->
                userLocation = location
            }
        }
    }

    val filteredEvents = remember(events, searchQuery, selectedFilterChip) {
        events.filter { event ->
            val matchesSearch = event.title.contains(searchQuery, ignoreCase = true) ||
                event.description.contains(searchQuery, ignoreCase = true) ||
                event.locationName.contains(searchQuery, ignoreCase = true)

            val matchesChip = when (selectedFilterChip) {
                "Hepsi" -> true
                "Ücretsiz" -> event.pricePerPerson == 0.0
                "Bugün" -> event.startDate.isTodayDate()
                "Hafta sonu" -> event.startDate.isWeekendDate()
                else -> event.category.lowercase() == selectedFilterChip.lowercase()
            }

            matchesSearch && matchesChip
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SectionHeader(title = "Sosyalleş & Keşfet")

        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            AppSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Anahtar kelime veya ilçe ara...",
                onClearClick = { searchQuery = "" },
                onSearchAction = {}
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { showMap = false },
                label = { Text("Liste") },
                leadingIcon = { Icon(Icons.Default.ViewAgenda, contentDescription = null) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (!showMap) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                )
            )
            AssistChip(
                onClick = {
                    showMap = true
                    if (!hasLocationPermission) {
                        locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                label = { Text("Harita") },
                leadingIcon = { Icon(Icons.Default.Map, contentDescription = null) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (showMap) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                )
            )
            AssistChip(
                onClick = {
                    if (hasLocationPermission) {
                        loadNearbyContent(context, viewModel) { location -> userLocation = location }
                    } else {
                        locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                label = { Text("Yakınımda") },
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) }
            )
        }

        Box(modifier = Modifier.padding(vertical = 4.dp)) {
            FilterChipRow(
                categories = filterChips,
                selectedCategory = selectedFilterChip,
                onCategorySelected = { selectedFilterChip = it }
            )
        }

        Text(
            text = "${filteredEvents.size} Etkinlik Bulundu",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            ),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        if (showMap) {
            NearbyMapContent(
                events = filteredEvents,
                userLocation = userLocation,
                hasLocationPermission = hasLocationPermission,
                onRequestPermission = {
                    locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                onEventClick = onEventClick
            )
        } else if (filteredEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(message = "Aradığınız kriterlerde eşleşen sonuç bulunamadı. Yeni filtreler deneyin.")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredEvents, key = { it.id }) { event ->
                    ElevatedEventCard(event = event, onClick = { onEventClick(event.id) })
                }
            }
        }
    }
}

@Composable
private fun NearbyMapContent(
    events: List<Event>,
    userLocation: LatLng?,
    hasLocationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onEventClick: (String) -> Unit
) {
    if (events.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(message = "Haritada gösterecek etkinlik bulunmuyor.")
        }
        return
    }

    val initialPosition = remember(userLocation, events) {
        userLocation ?: events.firstOrNull()?.let { LatLng(it.latitude, it.longitude) } ?: LatLng(41.0082, 28.9784)
    }
    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(initialPosition) {
        cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(initialPosition, 11f))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
            uiSettings = MapUiSettings(
                myLocationButtonEnabled = hasLocationPermission,
                compassEnabled = true,
                zoomControlsEnabled = false
            )
        ) {
            events.filter { it.latitude != 0.0 || it.longitude != 0.0 }.forEach { event ->
                Marker(
                    state = MarkerState(position = LatLng(event.latitude, event.longitude)),
                    title = event.title,
                    snippet = buildString {
                        append(event.locationName)
                        event.distanceKm?.let { append(" • ${String.format(Locale.US, "%.1f km", it)}") }
                    },
                    onClick = {
                        onEventClick(event.id)
                        true
                    }
                )
            }
        }

        if (!hasLocationPermission) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .zIndex(1f)
                    .clickable(onClick = onRequestPermission)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Yakın etkinlikleri görmek için konum izni ver")
                }
            }
        }
    }
}

private fun String.parseEventDate(): Calendar? {
    val parser = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR"))
    return runCatching {
        Calendar.getInstance().apply {
            time = parser.parse(this@parseEventDate) ?: return null
        }
    }.getOrNull()
}

private fun String.isTodayDate(): Boolean {
    val eventCalendar = parseEventDate() ?: return false
    val today = Calendar.getInstance()
    return eventCalendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        eventCalendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
}

private fun String.isWeekendDate(): Boolean {
    val eventCalendar = parseEventDate() ?: return false
    return eventCalendar.get(Calendar.DAY_OF_WEEK) in listOf(Calendar.SATURDAY, Calendar.SUNDAY)
}

@SuppressLint("MissingPermission")
private fun loadNearbyContent(
    context: android.content.Context,
    viewModel: AppViewModel,
    onLocationResolved: (LatLng) -> Unit
) {
    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    fusedClient.lastLocation
        .addOnSuccessListener { location ->
            val resolved = if (location != null) {
                LatLng(location.latitude, location.longitude)
            } else {
                LatLng(41.0082, 28.9784)
            }
            onLocationResolved(resolved)
            viewModel.refreshNearby(resolved.latitude, resolved.longitude)
        }
        .addOnFailureListener {
            val fallback = LatLng(41.0082, 28.9784)
            onLocationResolved(fallback)
            viewModel.refreshNearby(fallback.latitude, fallback.longitude)
        }
}

private fun hasAnyLocationPermission(context: android.content.Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@Composable
fun ElevatedEventCard(
    event: Event,
    onClick: () -> Unit
) {
    androidx.compose.material3.ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val catColor = getCategoryColor(event.category)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(catColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CategoryIcon(category = event.category, tint = catColor, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = event.category,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = catColor
                        )
                    )
                }

                Text(
                    text = if (event.pricePerPerson == 0.0) "Ücretsiz" else "${event.pricePerPerson.toInt()} ₺",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 26.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = event.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = event.startDate,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = buildString {
                                append("${event.district}, ${event.city}")
                                event.distanceKm?.let { append(" • ${String.format(Locale.US, "%.1f km", it)}") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val remaining = event.maxParticipants - event.currentParticipants
                    Text(
                        text = if (remaining <= 0) "Yer Kalmadı" else "$remaining Kişilik Kontenjan",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (remaining <= 3 && remaining > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = "Düzenleyen: ${event.organizerName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}
