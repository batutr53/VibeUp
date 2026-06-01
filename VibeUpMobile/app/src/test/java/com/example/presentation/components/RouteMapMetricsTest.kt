package com.example.presentation.components

import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteMapMetricsTest {

    @Test
    fun decodeRoutePolyline_decodesGooglePolylineFormat() {
        val points = decodeRoutePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")

        assertEquals(3, points.size)
        assertEquals(38.5, points[0].latitude, 0.00001)
        assertEquals(-120.2, points[0].longitude, 0.00001)
        assertEquals(43.252, points[2].latitude, 0.00001)
        assertEquals(-126.453, points[2].longitude, 0.00001)
    }

    @Test
    fun calculateRouteProgressMetrics_reportsRemainingRouteAndDeviation() {
        val route = listOf(
            LatLng(41.0, 29.0),
            LatLng(41.01, 29.0),
            LatLng(41.02, 29.0)
        )

        val metrics = calculateRouteProgressMetrics(
            routePoints = route,
            currentLocation = LatLng(41.0105, 29.0005),
            totalDistanceKm = 2.2,
            estimatedDurationMinutes = 60
        )!!

        assertEquals(50, metrics.progressPercent)
        assertEquals(30, metrics.estimatedArrivalMinutes)
        assertTrue(metrics.remainingDistanceKm in 1.0..1.2)
        assertTrue(metrics.deviationMeters in 60.0..80.0)
    }

    @Test
    fun appendRouteTrailPoint_ignoresNearbyPoints() {
        val start = LatLng(41.0, 29.0)
        val nearby = LatLng(41.00001, 29.0)
        val distant = LatLng(41.001, 29.0)

        val initial = appendRouteTrailPoint(emptyList(), start)
        val unchanged = appendRouteTrailPoint(initial, nearby)
        val extended = appendRouteTrailPoint(unchanged, distant)

        assertEquals(1, unchanged.size)
        assertEquals(2, extended.size)
    }
}
