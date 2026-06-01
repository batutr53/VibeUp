package com.example.presentation.components

import com.google.android.gms.maps.model.LatLng
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class RouteProgressMetrics(
    val remainingDistanceKm: Double,
    val progressPercent: Int,
    val deviationMeters: Double,
    val estimatedArrivalMinutes: Int
)

fun calculateRouteProgressMetrics(
    routePoints: List<LatLng>,
    currentLocation: LatLng?,
    totalDistanceKm: Double,
    estimatedDurationMinutes: Int
): RouteProgressMetrics? {
    if (routePoints.isEmpty() || currentLocation == null) return null

    val nearestIndex = routePoints.indices.minByOrNull { index ->
        routeDistanceMeters(currentLocation, routePoints[index])
    } ?: return null
    val deviationMeters = routeDistanceMeters(currentLocation, routePoints[nearestIndex])
    val remainingRouteMeters = routePoints
        .drop(nearestIndex)
        .zipWithNext(::routeDistanceMeters)
        .sum()
    val fallbackTotalMeters = totalDistanceKm.coerceAtLeast(0.0) * 1000
    val routeTotalMeters = routePoints.zipWithNext(::routeDistanceMeters).sum().takeIf { it > 0 } ?: fallbackTotalMeters
    val remainingMeters = remainingRouteMeters.coerceAtMost(routeTotalMeters)
    val remainingRatio = if (routeTotalMeters > 0) remainingMeters / routeTotalMeters else 0.0

    return RouteProgressMetrics(
        remainingDistanceKm = remainingMeters / 1000,
        progressPercent = ((1 - remainingRatio) * 100).roundToInt().coerceIn(0, 100),
        deviationMeters = deviationMeters,
        estimatedArrivalMinutes = (estimatedDurationMinutes * remainingRatio).roundToInt().coerceAtLeast(0)
    )
}

fun appendRouteTrailPoint(trail: List<LatLng>, point: LatLng, minimumDistanceMeters: Double = 8.0): List<LatLng> {
    val lastPoint = trail.lastOrNull()
    return if (lastPoint == null || routeDistanceMeters(lastPoint, point) >= minimumDistanceMeters) {
        (trail + point).takeLast(600)
    } else {
        trail
    }
}

fun formatEta(minutes: Int): String = when {
    minutes <= 0 -> "Varış noktası"
    minutes < 60 -> "~$minutes dk"
    else -> "~${minutes / 60} sa ${minutes % 60} dk"
}

fun decodeRoutePolyline(encoded: String?): List<LatLng> {
    if (encoded.isNullOrBlank()) return emptyList()

    val points = mutableListOf<LatLng>()
    var index = 0
    var latitude = 0
    var longitude = 0
    while (index < encoded.length) {
        val latitudeDelta = decodePolylineValue(encoded, index)
        index = latitudeDelta.nextIndex
        latitude += latitudeDelta.value

        val longitudeDelta = decodePolylineValue(encoded, index)
        index = longitudeDelta.nextIndex
        longitude += longitudeDelta.value

        points += LatLng(latitude / 1E5, longitude / 1E5)
    }
    return points
}

private data class DecodedPolylineValue(val value: Int, val nextIndex: Int)

private fun decodePolylineValue(encoded: String, startIndex: Int): DecodedPolylineValue {
    var index = startIndex
    var result = 0
    var shift = 0
    var chunk: Int
    do {
        chunk = encoded[index++].code - 63
        result = result or ((chunk and 0x1f) shl shift)
        shift += 5
    } while (chunk >= 0x20 && index < encoded.length)
    val value = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
    return DecodedPolylineValue(value, index)
}

private fun routeDistanceMeters(first: LatLng, second: LatLng): Double {
    val radiusMeters = 6371000.0
    val deltaLat = Math.toRadians(second.latitude - first.latitude)
    val deltaLng = Math.toRadians(second.longitude - first.longitude)
    val a = sin(deltaLat / 2).pow(2) +
        cos(Math.toRadians(first.latitude)) *
        cos(Math.toRadians(second.latitude)) *
        sin(deltaLng / 2).pow(2)
    return radiusMeters * 2 * atan2(sqrt(a), sqrt(1 - a))
}
