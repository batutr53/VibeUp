package com.example.data.repository

import com.example.data.api.ApiCallHandler
import com.example.data.api.ApiResponse
import com.example.data.api.CategoryResponseDto
import com.example.data.api.CreateReviewRequestDto
import com.example.data.api.CreateTeamJoinRequestDto
import com.example.data.api.LoginRequestDto
import com.example.data.api.RefreshTokenRequestDto
import com.example.data.api.RegisterDeviceTokenRequestDto
import com.example.data.api.RegisterRequestDto
import com.example.data.api.RemoveDeviceTokenRequestDto
import com.example.data.api.VibeUpApiService
import com.example.data.api.toCreateRequest
import com.example.data.api.toDomain
import com.example.data.api.toNormalizedKey
import com.example.data.api.toUpdateProfileRequest
import com.example.data.mapper.toDomain as toReviewDomain
import com.example.data.preference.SessionManager
import com.example.domain.model.Event
import com.example.domain.model.EventInvitation
import com.example.domain.model.Reservation
import com.example.domain.model.Review
import com.example.domain.model.Team
import com.example.domain.model.User
import com.example.domain.model.Venue
import com.example.domain.model.VenueOwnerCalendarDay
import com.example.domain.model.VenueOwnerDashboard
import com.example.domain.model.VenueOwnerReservationOperation
import com.example.domain.model.VenueSlot
import com.example.domain.repository.AppRepository
import com.example.domain.repository.NetworkResult
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AppRepositoryImpl(
    private val sessionManager: SessionManager? = null,
    private val apiService: VibeUpApiService? = null
) : AppRepository {

    private val scope = CoroutineScope(Dispatchers.IO)
    private var cachedCategories: List<CategoryResponseDto> = emptyList()
    private var nearbyLatitude: Double? = null
    private var nearbyLongitude: Double? = null
    private var nearbyRadiusKm: Double = 20.0

    init {
        sessionManager?.let { sm ->
            scope.launch {
                sm.userFlow.collect { user ->
                    _currentUserState.value = user
                }
            }
        }
        if (apiService != null) {
            scope.launch {
                loadInitialData()
            }
        }
    }

    private val _currentUserState = MutableStateFlow<User?>(null)
    override val currentUserState: StateFlow<User?> = _currentUserState.asStateFlow()

    private val _eventsState = MutableStateFlow<List<Event>>(emptyList())
    override val eventsState: StateFlow<List<Event>> = _eventsState.asStateFlow()

    private val _teamsState = MutableStateFlow<List<Team>>(emptyList())
    override val teamsState: StateFlow<List<Team>> = _teamsState.asStateFlow()

    private val _venuesState = MutableStateFlow<List<Venue>>(emptyList())
    override val venuesState: StateFlow<List<Venue>> = _venuesState.asStateFlow()

    private val _reservationsState = MutableStateFlow<List<Reservation>>(emptyList())
    override val reservationsState: StateFlow<List<Reservation>> = _reservationsState.asStateFlow()

    private suspend fun loadInitialData() {
        try {
            val categoriesRes = apiService?.getCategories()
            if (categoriesRes?.success == true && categoriesRes.data != null) {
                cachedCategories = categoriesRes.data
            }
        } catch (e: Exception) {
            android.util.Log.e("VibeUpApi", "Failed to load categories", e)
        }

        try {
            val eventsRes = apiService?.getEvents(
                latitude = nearbyLatitude,
                longitude = nearbyLongitude,
                radiusKm = if (nearbyLatitude != null && nearbyLongitude != null) nearbyRadiusKm else null,
                sortByDistance = nearbyLatitude != null && nearbyLongitude != null
            )
            if (eventsRes?.success == true && eventsRes.data != null) {
                _eventsState.value = eventsRes.data.items.map { it.toDomain() }
            }
        } catch (e: Exception) {
            android.util.Log.e("VibeUpApi", "Failed to load events initial data", e)
        }

        try {
            val teamsRes = apiService?.getTeams()
            if (teamsRes?.success == true && teamsRes.data != null) {
                _teamsState.value = teamsRes.data.items.map { it.toDomain() }
            }
        } catch (e: Exception) {
            android.util.Log.e("VibeUpApi", "Failed to load teams initial data", e)
        }

        try {
            val venuesRes = apiService?.getVenues(
                latitude = nearbyLatitude,
                longitude = nearbyLongitude,
                radiusKm = if (nearbyLatitude != null && nearbyLongitude != null) nearbyRadiusKm else null,
                sortByDistance = nearbyLatitude != null && nearbyLongitude != null
            )
            if (venuesRes?.success == true && venuesRes.data != null) {
                _venuesState.value = venuesRes.data.items.map { it.toDomain() }
            }
        } catch (e: Exception) {
            android.util.Log.e("VibeUpApi", "Failed to load venues initial data", e)
        }

        try {
            val reservationsRes = apiService?.getMyReservations()
            if (reservationsRes?.success == true && reservationsRes.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                _reservationsState.value = reservationsRes.data.items.map { it.toDomain(currentUserId) }
            }
        } catch (e: Exception) {
            android.util.Log.e("VibeUpApi", "Failed to load reservations initial data", e)
        }
    }

    private suspend fun fetchProfileMe() {
        try {
            val res = apiService?.getCurrentUser()
            if (res?.success == true && res.data != null) {
                val user = res.data.toDomain()
                _currentUserState.value = user
                sessionManager?.saveSession(
                    user,
                    sessionManager.getAccessToken().orEmpty(),
                    sessionManager.getRefreshToken().orEmpty()
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun <T> getApiErrorMessage(response: ApiResponse<T>, defaultMsg: String): String {
        val errorsPart = response.errors?.joinToString("\n")
        return if (!errorsPart.isNullOrBlank()) {
            errorsPart
        } else {
            response.message ?: defaultMsg
        }
    }

    override suspend fun login(emailOrPhone: String, password: String): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.login(LoginRequestDto(emailOrPhone, password))
            if (response.success && response.data != null) {
                val data = response.data
                val domainUser = data.user.toDomain()
                sessionManager?.saveSession(domainUser, data.accessToken, data.refreshToken)
                _currentUserState.value = domainUser
                scope.launch { loadInitialData() }
                Result.success(domainUser)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Giriş başarısız.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun register(fullName: String, email: String, phone: String, password: String): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.register(RegisterRequestDto(fullName, email, phone, password))
            if (response.success && response.data != null) {
                val data = response.data
                val domainUser = data.user.toDomain()
                sessionManager?.saveSession(domainUser, data.accessToken, data.refreshToken)
                _currentUserState.value = domainUser
                scope.launch { loadInitialData() }
                Result.success(domainUser)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kayıt başarısız.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun logout(): Result<Unit> {
        if (apiService != null) {
            try {
                val refreshToken = sessionManager?.getRefreshToken()
                if (!refreshToken.isNullOrBlank()) {
                    apiService.logout(RefreshTokenRequestDto(refreshToken))
                }
            } catch (_: Exception) {
            }
        }

        sessionManager?.clearSession()
        _currentUserState.value = null
        return Result.success(Unit)
    }

    override suspend fun updateProfile(user: User): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.updateProfile(user.toUpdateProfileRequest())
            if (response.success && response.data != null) {
                val updatedUser = response.data.toDomain()
                sessionManager?.saveSession(
                    updatedUser,
                    sessionManager?.getAccessToken().orEmpty(),
                    sessionManager?.getRefreshToken().orEmpty()
                )
                _currentUserState.value = updatedUser
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil bilgileri güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updateAvatar(byteArray: ByteArray, fileName: String): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val requestFile = byteArray.toRequestBody("image/*".toMediaType())
            val body = MultipartBody.Part.createFormData("file", fileName, requestFile)
            val response = apiService.uploadAvatar(body)

            if (response.success && response.data != null) {
                val updatedUser = response.data.toDomain()
                sessionManager?.saveSession(
                    updatedUser,
                    sessionManager?.getAccessToken().orEmpty(),
                    sessionManager?.getRefreshToken().orEmpty()
                )
                _currentUserState.value = updatedUser
                Result.success(updatedUser)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil fotoğrafı güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun registerDevice(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val token = resolveBestNotificationToken()
            val response = apiService.registerDeviceToken(
                RegisterDeviceTokenRequestDto(
                    token = token,
                    platform = "Android",
                    deviceName = sessionManager?.getInstallationId()?.takeIf { it.isNotBlank() } ?: android.os.Build.MODEL
                )
            )
            if (response.success) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Bildirim cihaz kaydı yapılamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun unregisterDevice(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val token = resolveBestNotificationToken()
            val response = apiService.removeDeviceToken(RemoveDeviceTokenRequestDto(token))
            if (response.success) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Bildirim cihaz kaydı kaldırılamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getEventById(eventId: String): Event? {
        if (apiService == null) return null

        return try {
            val response = apiService.getEventById(eventId)
            if (response.success && response.data != null) response.data.toDomain() else null
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun createEvent(event: Event): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val categoryId = resolveCategoryId(event.category)
                ?: return Result.failure(Exception("Etkinlik kategorisi backend ile eşleşmedi: ${event.category}"))

            val response = apiService.createEvent(event.toCreateRequest(categoryId))
            if (response.success && response.data != null) {
                val createdEvent = response.data.toDomain()
                _eventsState.update { current -> listOf(createdEvent) + current }
                fetchProfileMe()
                Result.success(createdEvent)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Etkinlik oluşturulamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updateEventCover(eventId: String, byteArray: ByteArray, fileName: String): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val requestFile = byteArray.toRequestBody("image/*".toMediaType())
            val body = MultipartBody.Part.createFormData("file", fileName, requestFile)
            val response = apiService.uploadEventCover(eventId, body)

            if (response.success && response.data != null) {
                val updatedEvent = response.data.toDomain()
                _eventsState.update { list ->
                    list.map { if (it.id == eventId) updatedEvent else it }
                }
                Result.success(updatedEvent)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Etkinlik görseli güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun joinEvent(eventId: String, userId: String): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val currentEvent = getEventById(eventId)
            val response = if (currentEvent?.participantIds?.contains(userId) == true) {
                apiService.cancelJoinEvent(eventId)
            } else {
                apiService.joinEvent(eventId)
            }

            if (response.success) {
                val updatedEvent = getEventById(eventId)
                    ?: return Result.failure(Exception("Güncel etkinlik detayı alınamadı."))

                _eventsState.update { list ->
                    list.map { if (it.id == eventId) updatedEvent else it }
                }
                fetchProfileMe()
                Result.success(updatedEvent)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "İşlem gerçekleştirilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun joinEventWaitlist(eventId: String): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.joinEventWaitlist(eventId)
            if (response.success) {
                val updatedEvent = getEventById(eventId)
                    ?: return Result.failure(Exception("Güncel etkinlik detayı alınamadı."))

                _eventsState.update { list ->
                    list.map { if (it.id == eventId) updatedEvent else it }
                }
                Result.success(updatedEvent)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Bekleme listesine eklenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun leaveEventWaitlist(eventId: String): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.leaveEventWaitlist(eventId)
            if (response.success) {
                val updatedEvent = getEventById(eventId)
                    ?: return Result.failure(Exception("Güncel etkinlik detayı alınamadı."))

                _eventsState.update { list ->
                    list.map { if (it.id == eventId) updatedEvent else it }
                }
                Result.success(updatedEvent)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Bekleme listesinden çıkılamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun searchUsers(query: String, page: Int, pageSize: Int): Result<List<User>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.searchUsers(query = query, page = page, pageSize = pageSize)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kullanıcılar alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getMyInvitations(): Result<List<EventInvitation>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getMyInvitations()
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Davetler alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun acceptInvitation(invitationId: String): Result<EventInvitation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.acceptInvitation(invitationId)
            if (response.success && response.data != null) {
                scope.launch { loadInitialData() }
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Davet kabul edilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun declineInvitation(invitationId: String): Result<EventInvitation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.declineInvitation(invitationId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Davet reddedilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun inviteToEvent(eventId: String, invitedUserId: String, message: String?): Result<EventInvitation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.inviteToEvent(
                eventId,
                com.example.data.api.CreateEventInvitationRequestDto(
                    invitedUserId = invitedUserId,
                    message = message
                )
            )
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Davet gönderilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getTeamById(teamId: String): Team? {
        if (apiService == null) return null

        return try {
            val response = apiService.getTeamById(teamId)
            if (response.success && response.data != null) response.data.toDomain() else null
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun createTeam(team: Team): Result<Team> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.createTeam(team.toCreateRequest())
            if (response.success && response.data != null) {
                val createdTeam = response.data.toDomain()
                _teamsState.update { current -> listOf(createdTeam) + current }
                Result.success(createdTeam)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Takım oluşturulamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun joinTeam(teamId: String, userId: String): Result<Team> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val team = getTeamById(teamId)
            val response = apiService.joinTeamRequest(
                teamId,
                CreateTeamJoinRequestDto(
                    message = "Takıma katılmak istiyorum.",
                    preferredPosition = team?.openPositions?.firstOrNull().orEmpty()
                )
            )

            if (response.success) {
                val updatedTeam = getTeamById(teamId) ?: throw Exception("Güncel takım detayları alınamadı.")
                _teamsState.update { list ->
                    list.map { if (it.id == teamId) updatedTeam else it }
                }
                Result.success(updatedTeam)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Takıma katılma isteği başarısız oldu.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun challengeTeam(teamId: String, text: String): Result<Unit> {
        return Result.failure(Exception("Takıma meydan okuma özelliği backend tarafından henüz desteklenmiyor."))
    }

    override suspend fun getVenueById(venueId: String): Venue? {
        if (apiService == null) return null

        return try {
            val response = apiService.getVenueById(venueId)
            if (response.success && response.data != null) {
                val venueDto = response.data
                val availabilityRes = apiService.getVenueAvailability(venueId)
                val slots = if (availabilityRes.success && availabilityRes.data != null) {
                    availabilityRes.data.map { it.toDomain() }
                } else {
                    venueDto.availableSlots.map { it.toDomain() }
                }
                venueDto.toDomain().copy(availableSlots = slots)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun createReservation(
        venueId: String,
        slotId: String,
        eventId: String?
    ): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.createReservation(
                com.example.data.api.CreateReservationRequestDto(
                    venueId = venueId,
                    slotId = slotId,
                    eventId = eventId
                )
            )

            if (response.success && response.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                val finalReservation = try {
                    val confirmResponse = apiService.confirmFakePayment(response.data.id)
                    if (confirmResponse.success && confirmResponse.data != null) {
                        confirmResponse.data.toDomain(currentUserId)
                    } else {
                        response.data.toDomain(currentUserId)
                    }
                } catch (_: Exception) {
                    response.data.toDomain(currentUserId)
                }

                _reservationsState.update { current -> listOf(finalReservation) + current }
                scope.launch { loadInitialData() }
                Result.success(finalReservation)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Rezervasyon başarısız.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getVenueOwnerDashboard(): Result<VenueOwnerDashboard> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getVenueOwnerDashboard()
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Mekan sahibi paneli alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getVenueOwnerReservations(
        venueId: String?,
        status: String?,
        date: String?,
        onlyUpcoming: Boolean?
    ): Result<List<VenueOwnerReservationOperation>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getVenueOwnerReservations(
                venueId = venueId,
                status = status,
                date = date,
                onlyUpcoming = onlyUpcoming
            )
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Mekan rezervasyonları alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getVenueOwnerCalendar(year: Int, month: Int): Result<List<VenueOwnerCalendarDay>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getVenueOwnerCalendar(year, month)
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Mekan takvimi alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getVenueOwnerSlots(venueId: String, date: String?): Result<List<VenueSlot>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getVenueOwnerSlots(venueId, date)
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Mekan slotları alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun createVenueOwnerSlot(venueId: String, startTimeIso: String, endTimeIso: String, price: Double): Result<List<VenueSlot>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.createVenueOwnerSlot(
                venueId,
                com.example.data.api.CreateVenueSlotRequestDto(
                    startTime = startTimeIso,
                    endTime = endTimeIso,
                    price = price
                )
            )
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Slot oluşturulamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun setVenueOwnerSlotAvailability(slotId: String, isAvailable: Boolean): Result<List<VenueSlot>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.setVenueOwnerSlotAvailability(
                slotId,
                com.example.data.api.SetVenueSlotAvailabilityRequestDto(isAvailable)
            )
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Slot durumu güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun cancelVenueOwnerReservation(reservationId: String, reason: String?): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.cancelVenueOwnerReservation(
                reservationId,
                com.example.data.api.CancelVenueOwnerReservationRequestDto(reason)
            )
            if (response.success && response.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                Result.success(response.data.toDomain(currentUserId))
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Rezervasyon iptal edilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun collectVenueOwnerRemainingPayment(reservationId: String): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.collectVenueOwnerRemainingPayment(reservationId)
            if (response.success && response.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                Result.success(response.data.toDomain(currentUserId))
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kalan ödeme tahsil edilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun completeVenueOwnerReservation(reservationId: String): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.completeVenueOwnerReservation(reservationId)
            if (response.success && response.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                Result.success(response.data.toDomain(currentUserId))
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Rezervasyon tamamlanamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun refreshNearby(latitude: Double, longitude: Double, radiusKm: Double): Result<Unit> {
        nearbyLatitude = latitude
        nearbyLongitude = longitude
        nearbyRadiusKm = radiusKm
        return refresh()
    }

    override suspend fun refresh(): Result<Unit> {
        return try {
            if (apiService != null) {
                loadInitialData()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getVenueReviews(venueId: String): NetworkResult<List<Review>> {
        return try {
            val response = apiService?.getVenueReviews(venueId)
            if (response?.success == true && response.data != null) {
                NetworkResult.Success(response.data.map { it.toReviewDomain() })
            } else {
                NetworkResult.Error(response?.message ?: "Yorumlar alınamadı.")
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun createReview(reviewedUserId: String?, venueId: String?, eventId: String?, rating: Int, comment: String): NetworkResult<Review> {
        return try {
            val response = apiService?.createReview(CreateReviewRequestDto(reviewedUserId, venueId, eventId, rating, comment))
            if (response?.success == true && response.data != null) {
                NetworkResult.Success(response.data.toReviewDomain())
            } else {
                NetworkResult.Error(response?.message ?: "Yorum yapılamadı.")
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    private suspend fun resolveCategoryId(categoryName: String): String? {
        if (cachedCategories.isEmpty()) {
            val categoriesRes = apiService?.getCategories()
            if (categoriesRes?.success == true && categoriesRes.data != null) {
                cachedCategories = categoriesRes.data
            }
        }

        return cachedCategories.firstOrNull {
            it.name.toNormalizedKey() == categoryName.toNormalizedKey() ||
                it.slug.toNormalizedKey() == categoryName.toNormalizedKey()
        }?.id
    }

    private suspend fun resolveBestNotificationToken(): String {
        val firebaseToken = runCatching { awaitFirebaseToken() }.getOrNull()
        if (!firebaseToken.isNullOrBlank()) {
            return firebaseToken
        }

        return sessionManager?.getInstallationId()
            ?: throw IllegalStateException("Cihaz kimliği üretilemedi.")
    }

    private suspend fun awaitFirebaseToken(): String? = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                if (continuation.isActive) {
                    continuation.resume(token)
                }
            }
            .addOnFailureListener {
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }
    }
}
