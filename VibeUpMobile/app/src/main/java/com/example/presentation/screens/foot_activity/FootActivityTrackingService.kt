package com.example.presentation.screens.foot_activity

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.VibeUpApp
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FootActivityTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var locationCallback: LocationCallback? = null
    private var eventId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val rideEventId = intent?.getStringExtra(EXTRA_EVENT_ID)
        if (rideEventId.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        eventId = rideEventId
        val notification = buildNotification(rideEventId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startLocationUpdates(rideEventId)
        return START_STICKY
    }

    override fun onDestroy() {
        stopLocationUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startLocationUpdates(rideEventId: String) {
        stopLocationUpdates()
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
            != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val fusedClient = LocationServices.getFusedLocationProviderClient(this)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L)
            .setMinUpdateIntervalMillis(5_000L)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                serviceScope.launch {
                    val repository = (application as VibeUpApp).container.appRepository
                    repository.sendFootActivityLocationPing(
                        eventId = rideEventId,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        speedKmh = if (location.hasSpeed()) location.speed * 3.6 else null,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy.toDouble() else null
                    )
                }
            }
        }
        locationCallback = callback
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { callback ->
            LocationServices.getFusedLocationProviderClient(this).removeLocationUpdates(callback)
        }
        locationCallback = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Yürüyüş/Koşu Takibi",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Canlı etkinlik sırasında konum paylaşımı"
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    private fun buildNotification(rideEventId: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_EVENT_ID, rideEventId)
                putExtra("type", "FootActivityStarted")
                putExtra("eventId", rideEventId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Canlı yürüyüş/koşu")
            .setContentText("Konumunuz etkinlik boyunca paylaşılıyor.")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "foot_activity_tracking"
        const val NOTIFICATION_ID = 9201
        const val EXTRA_EVENT_ID = "foot_activity_event_id"
    }
}

object FootActivityTrackingHelper {

    fun isActiveSession(sessionStatus: String?): Boolean {
        val status = sessionStatus.orEmpty()
        return status.equals("InProgress", ignoreCase = true) ||
            status.equals("AtRestStop", ignoreCase = true) ||
            status.equals("Briefing", ignoreCase = true)
    }

    fun start(context: Context, eventId: String) {
        val intent = Intent(context, FootActivityTrackingService::class.java).apply {
            putExtra(FootActivityTrackingService.EXTRA_EVENT_ID, eventId)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, FootActivityTrackingService::class.java))
    }
}
