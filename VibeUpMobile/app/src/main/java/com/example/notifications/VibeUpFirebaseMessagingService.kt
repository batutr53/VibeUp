package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.api.ApiConfig
import com.example.data.api.RegisterDeviceTokenRequestDto
import com.example.data.api.VibeUpApiService
import com.example.data.preference.SessionManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.UUID

class VibeUpFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        CoroutineScope(Dispatchers.IO).launch {
            registerToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "VibeUp"
        val body = message.notification?.body ?: message.data["body"] ?: "Yeni bir bildirimin var."
        showNotification(title, body)
    }

    private suspend fun registerToken(token: String) {
        val sessionManager = SessionManager(applicationContext)
        val accessToken = sessionManager.getAccessToken() ?: return

        val api = createApi(accessToken)
        runCatching {
            api.registerDeviceToken(
                RegisterDeviceTokenRequestDto(
                    token = token,
                    platform = "Android",
                    deviceName = Build.MODEL
                )
            )
        }
    }

    private fun createApi(accessToken: String): VibeUpApiService {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                chain.proceed(
                    chain.request()
                        .newBuilder()
                        .header("Authorization", "Bearer $accessToken")
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json")
                        .build()
                )
            })
            .build()

        return Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(VibeUpApiService::class.java)
    }

    private fun showNotification(title: String, body: String) {
        createChannelIfNeeded()

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(this).notify(UUID.randomUUID().hashCode(), notification)
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "VibeUp Bildirimleri",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Etkinlik, sohbet ve rezervasyon bildirimleri"
        }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "vibeup_general"
    }
}
