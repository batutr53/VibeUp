package com.example.presentation.screens.foot_activity

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.FootActivityDetail
import com.example.domain.model.FootActivityLiveStatus
import com.example.presentation.components.appendRouteTrailPoint
import com.example.presentation.components.calculateRouteProgressMetrics
import com.example.presentation.components.formatEta
import com.example.presentation.viewmodel.AppViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
@Composable
fun FootActivityLiveScreen(
    viewModel: AppViewModel,
    eventId: String,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var liveStatus by remember { mutableStateOf<FootActivityLiveStatus?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var myLat by remember { mutableStateOf<Double?>(null) }
    var myLng by remember { mutableStateOf<Double?>(null) }
    var routeTrail by remember(eventId) { mutableStateOf(emptyList<LatLng>()) }
    val activeRestStops = remember { mutableStateMapOf<String, Boolean>() }
    var endReachedSent by remember { mutableStateOf(false) }

    val hasFineLocation = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    var locationGranted by remember { mutableStateOf(hasFineLocation) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        locationGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!locationGranted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
                )
            )
        }
    }

    fun refreshLiveStatus() {
        viewModel.getFootActivityLiveStatus(eventId) { result ->
            result.onSuccess { liveStatus = it }.onFailure { loadError = it.message }
            isLoading = false
        }
    }

    LaunchedEffect(eventId) {
        refreshLiveStatus()
        while (true) {
            delay(15_000)
            refreshLiveStatus()
        }
    }

    DisposableEffect(eventId, locationGranted, liveStatus?.sessionStatus) {
        val sessionStatus = liveStatus?.sessionStatus
        if (locationGranted && FootActivityTrackingHelper.isActiveSession(sessionStatus)) {
            FootActivityTrackingHelper.start(context, eventId)
        } else {
            FootActivityTrackingHelper.stop(context)
        }
        onDispose { }
    }

    DisposableEffect(eventId, locationGranted, liveStatus?.detail) {
        if (!locationGranted || liveStatus?.detail == null) {
            onDispose { }
        } else {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val detail = liveStatus!!.detail
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L)
                .setMinUpdateIntervalMillis(5_000L)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val location = result.lastLocation ?: return
                    myLat = location.latitude
                    myLng = location.longitude
                    routeTrail = appendRouteTrailPoint(routeTrail, LatLng(location.latitude, location.longitude))

                    handleGeofences(
                        detail = detail,
                        lat = location.latitude,
                        lng = location.longitude,
                        activeRestStops = activeRestStops,
                        endReachedSent = { endReachedSent },
                        onEndReachedSent = { endReachedSent = true },
                        onGeofence = { eventType, restStopId ->
                            viewModel.sendFootActivityGeofenceEvent(
                                eventId = eventId,
                                eventType = eventType,
                                restStopId = restStopId,
                                latitude = location.latitude,
                                longitude = location.longitude
                            ) { geofenceResult ->
                                geofenceResult.onFailure { error ->
                                    Toast.makeText(context, error.message ?: "Geofence hatası", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }
            }
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            onDispose { fusedClient.removeLocationUpdates(callback) }
        }
    }

    val detail = liveStatus?.detail
    val routePoints = remember(detail?.routePolyline) {
        detail?.routePolyline?.let { RouteDirectionsHelper.decodePolyline(it) }.orEmpty()
    }
    val routeMetrics = remember(routePoints, myLat, myLng, detail) {
        calculateRouteProgressMetrics(
            routePoints = routePoints,
            currentLocation = if (myLat != null && myLng != null) LatLng(myLat!!, myLng!!) else null,
            totalDistanceKm = detail?.totalDistanceKm ?: 0.0,
            estimatedDurationMinutes = detail?.estimatedDurationMinutes ?: 0
        )
    }
    val initialCameraTarget = remember(detail, myLat, myLng) {
        when {
            myLat != null && myLng != null -> LatLng(myLat!!, myLng!!)
            detail != null -> LatLng(detail.startLatitude, detail.startLongitude)
            else -> LatLng(41.0082, 28.9784)
        }
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialCameraTarget, 12f)
    }
    LaunchedEffect(initialCameraTarget) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(initialCameraTarget, 12f)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Canlı Yürüyüş/Koşu", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { refreshLiveStatus() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile")
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            loadError != null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(loadError ?: "Hata")
            }
            detail == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Canlı durum bulunamadı.")
            }
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Durum: ${liveStatus?.sessionStatus.orEmpty()}", fontWeight = FontWeight.Bold)
                        Text("${liveStatus?.approvedParticipantCount ?: 0} katılımcı • ${liveStatus?.completedCount ?: 0} bitirdi")
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(isMyLocationEnabled = locationGranted),
                        uiSettings = MapUiSettings(myLocationButtonEnabled = locationGranted, compassEnabled = true)
                    ) {
                        if (routePoints.isNotEmpty()) {
                            Polyline(
                                points = routePoints,
                                color = MaterialTheme.colorScheme.primary,
                                width = 10f
                            )
                        }
                        if (routeTrail.size > 1) {
                            Polyline(
                                points = routeTrail,
                                color = MaterialTheme.colorScheme.tertiary,
                                width = 12f
                            )
                        }
                        Marker(state = MarkerState(LatLng(detail.startLatitude, detail.startLongitude)), title = detail.startLabel)
                        Marker(state = MarkerState(LatLng(detail.endLatitude, detail.endLongitude)), title = detail.endLabel)
                        detail.restStops.forEach { stop ->
                            Marker(state = MarkerState(LatLng(stop.latitude, stop.longitude)), title = stop.name)
                        }
                        liveStatus?.participants.orEmpty().forEach { participant ->
                            val lat = participant.latitude ?: return@forEach
                            val lng = participant.longitude ?: return@forEach
                            Marker(state = MarkerState(LatLng(lat, lng)), title = participant.fullName, snippet = participant.fitnessLevel)
                        }
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Rota: ${detail.startLabel} → ${detail.endLabel}", fontWeight = FontWeight.SemiBold)
                        Text("${String.format("%.1f", detail.totalDistanceKm)} km • Molada: ${liveStatus?.atRestStopCount ?: 0}")
                        routeMetrics?.let { metrics ->
                            Text("İlerleme: %${metrics.progressPercent} • Kalan: ${String.format("%.1f", metrics.remainingDistanceKm)} km • ETA: ${formatEta(metrics.estimatedArrivalMinutes)}")
                            if (metrics.deviationMeters > FOOT_ROUTE_DEVIATION_WARNING_METERS) {
                                Text(
                                    "Rota sapması: ${metrics.deviationMeters.toInt()} m. Planlanan rotaya dönün.",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (!locationGranted) {
                            Text("Konum izni gerekli — geofence ve canlı takip çalışmaz.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

private const val FOOT_ROUTE_DEVIATION_WARNING_METERS = 100.0

private fun handleGeofences(
    detail: FootActivityDetail,
    lat: Double,
    lng: Double,
    activeRestStops: MutableMap<String, Boolean>,
    endReachedSent: () -> Boolean,
    onEndReachedSent: () -> Unit,
    onGeofence: (eventType: String, restStopId: String?) -> Unit
) {
    detail.restStops.forEach { stop ->
        val distance = distanceMeters(lat, lng, stop.latitude, stop.longitude)
        val inside = distance <= stop.geofenceRadiusMeters
        val wasInside = activeRestStops[stop.id] == true
        when {
            inside && !wasInside -> {
                activeRestStops[stop.id] = true
                onGeofence("RestStopEnter", stop.id.ifBlank { null })
            }
            !inside && wasInside -> {
                activeRestStops[stop.id] = false
                onGeofence("RestStopExit", stop.id.ifBlank { null })
            }
        }
    }

    val endDistance = distanceMeters(lat, lng, detail.endLatitude, detail.endLongitude)
    if (endDistance <= 150 && !endReachedSent()) {
        onEndReachedSent()
        onGeofence("EndReached", null)
    }
}

private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}
