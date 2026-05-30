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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.example.domain.model.Venue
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private sealed interface MapResultItem {
    val id: String
    val title: String
    val latitude: Double
    val longitude: Double
    val distanceKm: Double?

    data class EventItem(val event: Event) : MapResultItem {
        override val id: String = event.id
        override val title: String = event.title
        override val latitude: Double = event.latitude
        override val longitude: Double = event.longitude
        override val distanceKm: Double? = event.distanceKm
    }

    data class VenueItem(val venue: Venue) : MapResultItem {
        override val id: String = venue.id
        override val title: String = venue.name
        override val latitude: Double = venue.latitude
        override val longitude: Double = venue.longitude
        override val distanceKm: Double? = venue.distanceKm
    }
}

private val IstanbulFallbackLocation = LatLng(41.0082, 28.9784)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    viewModel: AppViewModel,
    preselectedCategory: String? = null,
    onEventClick: (String) -> Unit,
    onVenueClick: (String) -> Unit
) {
    val context = LocalContext.current
    val events by viewModel.events.collectAsState()
    val venues by viewModel.venues.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterChip by remember { mutableStateOf(preselectedCategory ?: "Hepsi") }
    var showMap by remember { mutableStateOf(false) }
    var hasLocationPermission by remember { mutableStateOf(hasAnyLocationPermission(context)) }
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var selectedRadiusKm by remember { mutableStateOf(20.0) }
    var lastSearchedCenter by remember { mutableStateOf<LatLng?>(null) }
    var lastSearchedRadius by remember { mutableStateOf(20.0) }
    var mapCenter by remember { mutableStateOf<LatLng?>(null) }
    var selectedMapItem by remember { mutableStateOf<MapResultItem?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refreshDiscoverContent() {
        val center = userLocation ?: lastSearchedCenter ?: IstanbulFallbackLocation
        userLocation = center
        mapCenter = center
        lastSearchedCenter = center
        lastSearchedRadius = selectedRadiusKm
        viewModel.refreshNearby(center.latitude, center.longitude, selectedRadiusKm)
        viewModel.refreshSocial()
        viewModel.refreshClubs()
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) {
            loadNearbyContent(context, viewModel, selectedRadiusKm) { location ->
                userLocation = location
                mapCenter = location
                lastSearchedCenter = location
                lastSearchedRadius = selectedRadiusKm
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
        "Motor",
        "Ücretsiz"
    )
    val radiusOptions = listOf(3.0, 10.0, 20.0, 40.0)

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            loadNearbyContent(context, viewModel, selectedRadiusKm) { location ->
                userLocation = location
                mapCenter = location
                lastSearchedCenter = location
                lastSearchedRadius = selectedRadiusKm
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
                "Motor" -> event.category.contains("motor", ignoreCase = true)
                else -> event.category.lowercase() == selectedFilterChip.lowercase()
            }

            matchesSearch && matchesChip
        }
    }

    val filteredVenues = remember(venues, searchQuery, selectedFilterChip) {
        venues.filter { venue ->
            val matchesSearch = venue.name.contains(searchQuery, ignoreCase = true) ||
                venue.description.contains(searchQuery, ignoreCase = true) ||
                venue.district.contains(searchQuery, ignoreCase = true) ||
                venue.address.contains(searchQuery, ignoreCase = true)

            val matchesChip = when (selectedFilterChip) {
                "Hepsi", "Bugün", "Hafta sonu" -> true
                "Ücretsiz" -> venue.pricePerHour == 0.0
                "Futbol" -> venue.type.equals("FootballField", ignoreCase = true)
                "Basketbol" -> venue.type.equals("BasketballCourt", ignoreCase = true)
                "Voleybol" -> venue.type.equals("VolleyballCourt", ignoreCase = true)
                "Tenis" -> venue.type.equals("TennisCourt", ignoreCase = true)
                "Kahve" -> venue.type.equals("Cafe", ignoreCase = true)
                "Sinema" -> venue.type.equals("Cinema", ignoreCase = true)
                else -> true
            }

            matchesSearch && matchesChip
        }
    }

    val searchAreaAvailable = remember(mapCenter, lastSearchedCenter, selectedRadiusKm, lastSearchedRadius) {
        val center = mapCenter
        val searched = lastSearchedCenter
        if (center == null || searched == null) {
            false
        } else {
            haversineKm(center, searched) > (selectedRadiusKm * 0.35) || selectedRadiusKm != lastSearchedRadius
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                isRefreshing = true
                refreshDiscoverContent()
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
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 12.dp, end = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SectionHeader(title = "Sosyalleş & Keşfet")
            }
            IconButton(
                onClick = {
                    scope.launch {
                        isRefreshing = true
                        refreshDiscoverContent()
                        delay(800)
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
                        loadNearbyContent(context, viewModel, selectedRadiusKm) { location ->
                            userLocation = location
                            mapCenter = location
                            lastSearchedCenter = location
                            lastSearchedRadius = selectedRadiusKm
                        }
                    } else {
                        locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                label = { Text("Yakınımda") },
                leadingIcon = { Icon(Icons.Default.MyLocation, contentDescription = null) }
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(radiusOptions) { radius ->
                FilterChip(
                    selected = selectedRadiusKm == radius,
                    onClick = {
                        selectedRadiusKm = radius
                        val center = userLocation ?: lastSearchedCenter ?: IstanbulFallbackLocation
                        userLocation = center
                        mapCenter = center
                        lastSearchedCenter = center
                        lastSearchedRadius = radius
                        viewModel.refreshNearby(center.latitude, center.longitude, radius)
                    },
                    label = { Text("${radius.toInt()} km") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                    )
                )
            }
        }

        Box(modifier = Modifier.padding(vertical = 4.dp)) {
            FilterChipRow(
                categories = filterChips,
                selectedCategory = selectedFilterChip,
                onCategorySelected = { selectedFilterChip = it }
            )
        }

        Text(
            text = "${filteredEvents.size} etkinlik • ${filteredVenues.size} mekan",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            ),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        if (showMap) {
            NearbyMapContent(
                events = filteredEvents,
                venues = filteredVenues,
                userLocation = userLocation,
                hasLocationPermission = hasLocationPermission,
                searchAreaAvailable = searchAreaAvailable,
                selectedMapItem = selectedMapItem,
                onRequestPermission = {
                    locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                onMapCenterChanged = { center -> mapCenter = center },
                onSearchArea = {
                    val center = mapCenter ?: userLocation ?: LatLng(41.0082, 28.9784)
                    viewModel.refreshNearby(center.latitude, center.longitude, selectedRadiusKm)
                    lastSearchedCenter = center
                    lastSearchedRadius = selectedRadiusKm
                },
                onEventClick = onEventClick,
                onVenueClick = onVenueClick,
                onMapItemSelected = { selectedMapItem = it }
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

}

@Composable
private fun NearbyMapContent(
    events: List<Event>,
    venues: List<Venue>,
    userLocation: LatLng?,
    hasLocationPermission: Boolean,
    searchAreaAvailable: Boolean,
    selectedMapItem: MapResultItem?,
    onRequestPermission: () -> Unit,
    onMapCenterChanged: (LatLng) -> Unit,
    onSearchArea: () -> Unit,
    onEventClick: (String) -> Unit,
    onVenueClick: (String) -> Unit,
    onMapItemSelected: (MapResultItem) -> Unit
) {
    if (events.isEmpty() && venues.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(message = "Haritada gösterecek etkinlik veya mekan bulunmuyor.")
        }
        return
    }

    val initialPosition = remember(userLocation, events, venues) {
        userLocation
            ?: events.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
            ?: venues.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
            ?: LatLng(41.0082, 28.9784)
    }
    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(initialPosition) {
        cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(initialPosition, 11f))
    }

    LaunchedEffect(cameraPositionState) {
        snapshotFlow { cameraPositionState.isMoving to cameraPositionState.position.target }
            .collect { (isMoving, target) ->
                if (!isMoving) {
                    onMapCenterChanged(target)
                }
            }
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
                        append("Etkinlik • ${event.locationName}")
                        event.distanceKm?.let { append(" • ${String.format(Locale.US, "%.1f km", it)}") }
                    },
                    onClick = {
                        onMapItemSelected(MapResultItem.EventItem(event))
                        true
                    }
                )
            }

            venues.filter { it.latitude != 0.0 || it.longitude != 0.0 }.forEach { venue ->
                Marker(
                    state = MarkerState(position = LatLng(venue.latitude, venue.longitude)),
                    title = venue.name,
                    snippet = buildString {
                        append("Mekan • ${venue.type}")
                        venue.distanceKm?.let { append(" • ${String.format(Locale.US, "%.1f km", it)}") }
                    },
                    onClick = {
                        onMapItemSelected(MapResultItem.VenueItem(venue))
                        true
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
                .zIndex(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasLocationPermission) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    tonalElevation = 4.dp,
                    modifier = Modifier.clickable(onClick = onRequestPermission)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Yakın sonuçlar için konum izni ver")
                    }
                }
            }

            if (searchAreaAvailable) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    tonalElevation = 8.dp,
                    modifier = Modifier.clickable(onClick = onSearchArea)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bu bölgede ara", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            color = Color.Transparent
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MapStatPill(
                            icon = Icons.Default.SportsSoccer,
                            label = "Etkinlik",
                            value = events.size.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        MapStatPill(
                            icon = Icons.Default.Storefront,
                            label = "Mekan",
                            value = venues.size.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                selectedMapItem?.let { item ->
                    when (item) {
                        is MapResultItem.EventItem -> SelectedEventMapCard(
                            event = item.event,
                            onClick = { onEventClick(item.event.id) }
                        )
                        is MapResultItem.VenueItem -> SelectedVenueMapCard(
                            venue = item.venue,
                            onClick = { onVenueClick(item.venue.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("$value $label", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SelectedEventMapCard(
    event: Event,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(getCategoryColor(event.category).copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryIcon(
                        category = event.category,
                        iconName = event.categoryIconName,
                        tint = getCategoryColor(event.category),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${event.locationName} • ${event.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Text(
                    text = if (event.pricePerPerson == 0.0) "Ücretsiz" else "${event.pricePerPerson.toInt()} ₺",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append(event.startDate)
                        event.distanceKm?.let { append(" • ${String.format(Locale.US, "%.1f km", it)}") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                )
                Text("Detaya Git", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun SelectedVenueMapCard(
    venue: Venue,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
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
                    Text(venue.name, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${venue.type} • ${venue.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Text(
                    text = "${venue.pricePerHour.toInt()} ₺",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append(if (venue.hasAvailableSlotToday) "Bugün müsait" else "Slotları kontrol et")
                        venue.distanceKm?.let { append(" • ${String.format(Locale.US, "%.1f km", it)}") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                )
                Text("Mekana Git", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
    radiusKm: Double,
    onLocationResolved: (LatLng) -> Unit
) {
    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    fusedClient.lastLocation
        .addOnSuccessListener { location ->
            val resolved = if (location != null && !location.isAndroidEmulatorDefaultLocation()) {
                LatLng(location.latitude, location.longitude)
            } else {
                IstanbulFallbackLocation
            }
            onLocationResolved(resolved)
            viewModel.refreshNearby(resolved.latitude, resolved.longitude, radiusKm)
        }
        .addOnFailureListener {
            val fallback = IstanbulFallbackLocation
            onLocationResolved(fallback)
            viewModel.refreshNearby(fallback.latitude, fallback.longitude, radiusKm)
        }
    }

private fun android.location.Location.isAndroidEmulatorDefaultLocation(): Boolean {
    return abs(latitude - 37.4219983) < 0.01 && abs(longitude - -122.084) < 0.01
}

private fun hasAnyLocationPermission(context: android.content.Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

private fun haversineKm(from: LatLng, to: LatLng): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(to.latitude - from.latitude)
    val dLon = Math.toRadians(to.longitude - from.longitude)
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)

    val a = sin(dLat / 2).pow(2.0) + sin(dLon / 2).pow(2.0) * cos(lat1) * cos(lat2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusKm * c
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
                        CategoryIcon(
                            category = event.category,
                            iconName = event.categoryIconName,
                            tint = catColor,
                            modifier = Modifier.size(16.dp)
                        )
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

            HorizontalDivider(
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
