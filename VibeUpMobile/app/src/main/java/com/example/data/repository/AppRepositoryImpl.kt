package com.example.data.repository

import com.example.data.api.ApiCallHandler
import com.example.data.api.ApiResponse
import com.example.data.api.CategoryResponseDto
import com.example.data.api.CreateTeamJoinRequestDto
import com.example.data.api.LoginRequestDto
import com.example.data.api.RefreshTokenRequestDto
import com.example.data.api.RegisterRequestDto
import com.example.data.api.VibeUpApiService
import com.example.data.api.toCreateRequest
import com.example.data.api.toDomain
import com.example.data.api.toNormalizedKey
import com.example.data.api.toUpdateProfileRequest
import com.example.data.preference.SessionManager
import com.example.domain.model.Event
import com.example.domain.model.Reservation
import com.example.domain.model.Team
import com.example.domain.model.User
import com.example.domain.model.Venue
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppRepositoryImpl(
    private val sessionManager: SessionManager? = null,
    private val apiService: VibeUpApiService? = null
) : AppRepository {

    private val scope = CoroutineScope(Dispatchers.IO)
    private var cachedCategories: List<CategoryResponseDto> = emptyList()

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
            val eventsRes = apiService?.getEvents()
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
            val venuesRes = apiService?.getVenues()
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
}
