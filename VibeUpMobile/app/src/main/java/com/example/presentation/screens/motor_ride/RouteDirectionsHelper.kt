package com.example.presentation.screens.motor_ride

import com.example.BuildConfig
import com.example.domain.model.RestStop
import com.google.android.gms.maps.model.LatLng
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

object RouteDirectionsHelper {

    data class RouteResult(
        val encodedPolyline: String,
        val distanceKm: Double,
        val durationMinutes: Int,
        val points: List<LatLng>
    )

    private val httpClient = OkHttpClient()

    suspend fun fetchRoute(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        restStops: List<RestStop> = emptyList()
    ): RouteResult? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.MAPS_API_KEY.trim()
        if (apiKey.isBlank() || apiKey == "YOUR_GOOGLE_MAPS_API_KEY") return@withContext null

        val origin = encodeLatLng(startLat, startLng)
        val destination = encodeLatLng(endLat, endLng)
        val waypoints = restStops.joinToString("|") { encodeLatLng(it.latitude, it.longitude) }
        val url = buildString {
            append("https://maps.googleapis.com/maps/api/directions/json?")
            append("origin=").append(origin)
            append("&destination=").append(destination)
            if (waypoints.isNotBlank()) {
                append("&waypoints=").append(waypoints)
            }
            append("&mode=driving")
            append("&key=").append(apiKey)
        }

        runCatching {
            val response = httpClient.newCall(Request.Builder().url(url).get().build()).execute()
            response.use { httpResponse ->
                if (!httpResponse.isSuccessful) return@runCatching null
                val body = httpResponse.body?.string().orEmpty()
                parseDirectionsResponse(body)
            }
        }.getOrNull()
    }

    private fun parseDirectionsResponse(body: String): RouteResult? {
        val root = JSONObject(body)
        if (root.optString("status") != "OK") return null
        val route = root.getJSONArray("routes").optJSONObject(0) ?: return null
        val encodedPolyline = route.getJSONObject("overview_polyline").getString("points")
        val legs = route.getJSONArray("legs")
        var totalMeters = 0
        var totalSeconds = 0
        for (index in 0 until legs.length()) {
            val leg = legs.getJSONObject(index)
            totalMeters += leg.getJSONObject("distance").getInt("value")
            totalSeconds += leg.getJSONObject("duration").getInt("value")
        }
        return RouteResult(
            encodedPolyline = encodedPolyline,
            distanceKm = totalMeters / 1000.0,
            durationMinutes = (totalSeconds / 60.0).toInt().coerceAtLeast(1),
            points = decodePolyline(encodedPolyline)
        )
    }

    private fun decodePolyline(encoded: String): List<LatLng> {
        val poly = ArrayList<LatLng>()
        var index = 0
        var lat = 0
        var lng = 0
        while (index < encoded.length) {
            var result = 0
            var shift = 0
            var b: Int
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val deltaLat = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lat += deltaLat

            result = 0
            shift = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val deltaLng = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lng += deltaLng

            poly.add(LatLng(lat / 1E5, lng / 1E5))
        }
        return poly
    }

    private fun encodeLatLng(lat: Double, lng: Double): String =
        URLEncoder.encode("$lat,$lng", Charsets.UTF_8.name())
}
