package com.example.di

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.data.api.*
import com.example.data.preference.SessionManager
import com.example.data.repository.AppRepositoryImpl
import com.example.domain.usecase.*
import com.example.data.api.FlexibleEntitlementsAdapterFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.MultipartBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class AppContainer(private val context: Context) {

    companion object {
        // Highly clear toggle switch to swap between Fake mode or Real network mode
        const val USE_REAL_API = true
    }

    val sessionManager: SessionManager by lazy {
        SessionManager(context)
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(FlexibleEntitlementsAdapterFactory)
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val baseUrl: String by lazy {
        ApiConfig.BASE_URL
    }

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    // HeadersInterceptor to handle Content-Type & Accept for both public and private clients
    private val headersInterceptor: Interceptor by lazy {
        Interceptor { chain ->
            val request = chain.request()
            val requestBuilder = request.newBuilder()
                .header("Accept", "application/json")
            if (request.body !is MultipartBody && request.header("Content-Type").isNullOrBlank()) {
                requestBuilder.header("Content-Type", "application/json")
            }
            chain.proceed(requestBuilder.build())
        }
    }

    // OkHttpClient exclusively for public endpoints (avoiding recursive dependency or header loops during login/refresh)
    private val publicOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(headersInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    // Public API Service for registration, login, and refresh token calls
    private val publicApiService: VibeUpApiService by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(publicOkHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(VibeUpApiService::class.java)
    }

    // AuthInterceptor to automatically prepend 'Authorization: Bearer <accessToken>' headers to requests
    private val authInterceptor: Interceptor by lazy {
        Interceptor { chain ->
            val requestBuilder = chain.request().newBuilder()
            val token = runBlocking { sessionManager.getAccessToken() }
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
            chain.proceed(requestBuilder.build())
        }
    }

    // TokenAuthenticator to trigger 401 token refreshes and retry requests
    private val tokenAuthenticator: Authenticator by lazy {
        object : Authenticator {
            override fun authenticate(route: Route?, response: Response): Request? {
                val refreshToken = runBlocking { sessionManager.getRefreshToken() } ?: return null

                synchronized(this) {
                    val currentToken = runBlocking { sessionManager.getAccessToken() }
                    val requestHeaderToken = response.request.header("Authorization")?.removePrefix("Bearer ")

                    if (requestHeaderToken != currentToken) {
                        return response.request.newBuilder()
                            .header("Authorization", "Bearer $currentToken")
                            .build()
                    }

                    return try {
                        val refreshResponse = runBlocking {
                            publicApiService.refreshToken(RefreshTokenRequestDto(refreshToken))
                        }
                        if (refreshResponse.success && refreshResponse.data != null) {
                            val newData = refreshResponse.data
                            runBlocking {
                                sessionManager.updateTokens(newData.accessToken, newData.refreshToken)
                            }
                            response.request.newBuilder()
                                .header("Authorization", "Bearer ${newData.accessToken}")
                                .build()
                        } else {
                            runBlocking { sessionManager.clearSession() }
                            null
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
            }
        }
    }

    private val authenticatedOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(headersInterceptor)
            .addInterceptor(loggingInterceptor)
            .authenticator(tokenAuthenticator)
            .build()
    }

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(authenticatedOkHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    val apiService: VibeUpApiService by lazy {
        retrofit.create(VibeUpApiService::class.java)
    }

    val chatApi: ChatApi by lazy {
        retrofit.create(ChatApi::class.java)
    }

    val signalRChatClient: com.example.data.signalr.SignalRChatClient by lazy {
        com.example.data.signalr.SignalRChatClient(ApiConfig.CHAT_HUB_URL)
    }

    val motorVoiceChatManager: com.example.presentation.screens.chat.MotorVoiceChatManager by lazy {
        com.example.presentation.screens.chat.MotorVoiceChatManager(context.applicationContext)
    }

    val chatRepository: com.example.data.repository.ChatRepositoryImpl by lazy {
        com.example.data.repository.ChatRepositoryImpl(
            chatApi = chatApi,
            sessionManager = sessionManager
        )
    }

    val appRepository: AppRepositoryImpl by lazy {
        AppRepositoryImpl(
            sessionManager = sessionManager,
            apiService = apiService
        )
    }

    val loginUseCase by lazy { LoginUseCase(appRepository) }
    val registerUseCase by lazy { RegisterUseCase(appRepository) }
    val logoutUseCase by lazy { LogoutUseCase(appRepository) }
    val registerDeviceUseCase by lazy { RegisterDeviceUseCase(appRepository) }
    val unregisterDeviceUseCase by lazy { UnregisterDeviceUseCase(appRepository) }
    val getCurrentUserUseCase by lazy { GetCurrentUserUseCase(appRepository) }

    val getEventsUseCase by lazy { GetEventsUseCase(appRepository) }
    val getEventByIdUseCase by lazy { GetEventByIdUseCase(appRepository) }
    val createEventUseCase by lazy { CreateEventUseCase(appRepository) }
    val updateEventCoverUseCase by lazy { UpdateEventCoverUseCase(appRepository) }
    val joinEventUseCase by lazy { JoinEventUseCase(appRepository) }
    val joinEventWaitlistUseCase by lazy { JoinEventWaitlistUseCase(appRepository) }
    val leaveEventWaitlistUseCase by lazy { LeaveEventWaitlistUseCase(appRepository) }
    val searchUsersUseCase by lazy { SearchUsersUseCase(appRepository) }
    val getMyInvitationsUseCase by lazy { GetMyInvitationsUseCase(appRepository) }
    val getOutgoingInvitationsUseCase by lazy { GetOutgoingInvitationsUseCase(appRepository) }
    val inviteToEventUseCase by lazy { InviteToEventUseCase(appRepository) }
    val inviteUsersToEventUseCase by lazy { InviteUsersToEventUseCase(appRepository) }
    val createEventShareLinkUseCase by lazy { CreateEventShareLinkUseCase(appRepository) }
    val acceptInvitationUseCase by lazy { AcceptInvitationUseCase(appRepository) }
    val declineInvitationUseCase by lazy { DeclineInvitationUseCase(appRepository) }
    val cancelInvitationUseCase by lazy { CancelInvitationUseCase(appRepository) }

    val getTeamsUseCase by lazy { GetTeamsUseCase(appRepository) }
    val getTeamByIdUseCase by lazy { GetTeamByIdUseCase(appRepository) }
    val createTeamUseCase by lazy { CreateTeamUseCase(appRepository) }
    val joinTeamUseCase by lazy { JoinTeamUseCase(appRepository) }
    val challengeTeamUseCase by lazy { ChallengeTeamUseCase(appRepository) }

    val getVenuesUseCase by lazy { GetVenuesUseCase(appRepository) }
    val getVenueByIdUseCase by lazy { GetVenueByIdUseCase(appRepository) }
    val getReservationsUseCase by lazy { GetReservationsUseCase(appRepository) }
    val createReservationUseCase by lazy { CreateReservationUseCase(appRepository) }
    val createVenueUseCase by lazy { CreateVenueUseCase(appRepository) }
    val uploadVenueOwnershipProofUseCase by lazy { UploadVenueOwnershipProofUseCase(appRepository) }
    val getAdminVenuesUseCase by lazy { GetAdminVenuesUseCase(appRepository) }
    val approveAdminVenueUseCase by lazy { ApproveAdminVenueUseCase(appRepository) }
    val rejectAdminVenueUseCase by lazy { RejectAdminVenueUseCase(appRepository) }
    val getVenueOwnerDashboardUseCase by lazy { GetVenueOwnerDashboardUseCase(appRepository) }
    val getVenueOwnerReservationsUseCase by lazy { GetVenueOwnerReservationsUseCase(appRepository) }
    val getVenueOwnerCalendarUseCase by lazy { GetVenueOwnerCalendarUseCase(appRepository) }
    val getVenueOwnerSlotsUseCase by lazy { GetVenueOwnerSlotsUseCase(appRepository) }
    val createVenueOwnerSlotUseCase by lazy { CreateVenueOwnerSlotUseCase(appRepository) }
    val setVenueOwnerSlotAvailabilityUseCase by lazy { SetVenueOwnerSlotAvailabilityUseCase(appRepository) }
    val cancelVenueOwnerReservationUseCase by lazy { CancelVenueOwnerReservationUseCase(appRepository) }
    val collectVenueOwnerRemainingPaymentUseCase by lazy { CollectVenueOwnerRemainingPaymentUseCase(appRepository) }
    val completeVenueOwnerReservationUseCase by lazy { CompleteVenueOwnerReservationUseCase(appRepository) }
    val markVenueOwnerReservationNoShowUseCase by lazy { MarkVenueOwnerReservationNoShowUseCase(appRepository) }
    val manualRefundVenueOwnerReservationUseCase by lazy { ManualRefundVenueOwnerReservationUseCase(appRepository) }
}
