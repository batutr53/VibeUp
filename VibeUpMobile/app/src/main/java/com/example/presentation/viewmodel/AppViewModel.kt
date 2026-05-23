package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.usecase.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppViewModel(
    private val appRepository: com.example.domain.repository.AppRepository,
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val registerDeviceUseCase: RegisterDeviceUseCase,
    private val unregisterDeviceUseCase: UnregisterDeviceUseCase,
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getEventsUseCase: GetEventsUseCase,
    private val getEventByIdUseCase: GetEventByIdUseCase,
    private val createEventUseCase: CreateEventUseCase,
    private val joinEventUseCase: JoinEventUseCase,
    private val joinEventWaitlistUseCase: JoinEventWaitlistUseCase,
    private val leaveEventWaitlistUseCase: LeaveEventWaitlistUseCase,
    private val getMyInvitationsUseCase: GetMyInvitationsUseCase,
    private val acceptInvitationUseCase: AcceptInvitationUseCase,
    private val declineInvitationUseCase: DeclineInvitationUseCase,
    private val getTeamsUseCase: GetTeamsUseCase,
    private val getTeamByIdUseCase: GetTeamByIdUseCase,
    private val createTeamUseCase: CreateTeamUseCase,
    private val joinTeamUseCase: JoinTeamUseCase,
    private val challengeTeamUseCase: ChallengeTeamUseCase,
    private val getVenuesUseCase: GetVenuesUseCase,
    private val getVenueByIdUseCase: GetVenueByIdUseCase,
    private val getReservationsUseCase: GetReservationsUseCase,
    private val createReservationUseCase: CreateReservationUseCase,
    private val getVenueOwnerDashboardUseCase: GetVenueOwnerDashboardUseCase
) : ViewModel() {

    // Global Reactive States matching Domain flows
    val currentUser = getCurrentUserUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val events = getEventsUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val teams = getTeamsUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val venues = getVenuesUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reservations = getReservationsUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // UI Local state indicators
    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _joinStatus = MutableStateFlow<String?>(null) // feedback messages
    val joinStatus: StateFlow<String?> = _joinStatus.asStateFlow()

    private val _reservationStatus = MutableStateFlow<ReservationUiState>(ReservationUiState.Idle)
    val reservationStatus: StateFlow<ReservationUiState> = _reservationStatus.asStateFlow()

    private val _eventInvitations = MutableStateFlow<List<EventInvitation>>(emptyList())
    val eventInvitations: StateFlow<List<EventInvitation>> = _eventInvitations.asStateFlow()

    private val _venueOwnerDashboard = MutableStateFlow<VenueOwnerDashboard?>(null)
    val venueOwnerDashboard: StateFlow<VenueOwnerDashboard?> = _venueOwnerDashboard.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _profileFeedback = MutableStateFlow<String?>(null)
    val profileFeedback: StateFlow<String?> = _profileFeedback.asStateFlow()

    // 1. Splash check
    fun checkSession(onNavigate: (Boolean) -> Unit) {
        viewModelScope.launch {
            kotlinx.coroutines.delay(1200) // sleek cinematic splash feel
            onNavigate(currentUser.value != null)
        }
    }

    // 2. Auth Flow
    fun loginUser(emailOrPhone: String, password: String, onSuccess: () -> Unit) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = loginUseCase(emailOrPhone, password)
            result.fold(
                onSuccess = {
                    _authState.value = AuthUiState.Success(it)
                    viewModelScope.launch { registerDeviceUseCase() }
                    refreshProfileFeatures()
                    onSuccess()
                },
                onFailure = {
                    _authState.value = AuthUiState.Error(it.message ?: "Giriş başarısız.")
                }
            )
        }
    }

    fun registerUser(fullName: String, email: String, phone: String, password: String, onSuccess: () -> Unit) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = registerUseCase(fullName, email, phone, password)
            result.fold(
                onSuccess = {
                    _authState.value = AuthUiState.Success(it)
                    viewModelScope.launch { registerDeviceUseCase() }
                    refreshProfileFeatures()
                    onSuccess()
                },
                onFailure = {
                    _authState.value = AuthUiState.Error(it.message ?: "Kayıt başarısız.")
                }
            )
        }
    }

    fun logoutUser(onSuccess: () -> Unit) {
        viewModelScope.launch {
            unregisterDeviceUseCase()
            logoutUseCase()
            onSuccess()
        }
    }

    // 3. Events Flow
    fun createNewEvent(event: Event, onResult: (Result<Event>) -> Unit) {
        viewModelScope.launch {
            val result = createEventUseCase(event)
            onResult(result)
        }
    }

    fun requestJoinEvent(eventId: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val result = joinEventUseCase(eventId, user.id)
            if (result.isSuccess) {
                _joinStatus.value = "Etkinlik durumu güncellendi."
            } else {
                _joinStatus.value = result.exceptionOrNull()?.message ?: "İşlem gerçekleştirilemedi."
            }
        }
    }

    fun clearJoinStatus() {
        _joinStatus.value = null
    }

    fun requestJoinEventWaitlist(eventId: String) {
        viewModelScope.launch {
            val result = joinEventWaitlistUseCase(eventId)
            _joinStatus.value = if (result.isSuccess) {
                "Bekleme listesine eklendin."
            } else {
                result.exceptionOrNull()?.message ?: "Bekleme listesi işlemi gerçekleştirilemedi."
            }
        }
    }

    fun requestLeaveEventWaitlist(eventId: String) {
        viewModelScope.launch {
            val result = leaveEventWaitlistUseCase(eventId)
            _joinStatus.value = if (result.isSuccess) {
                "Bekleme listesinden ayrıldın."
            } else {
                result.exceptionOrNull()?.message ?: "Bekleme listesi işlemi gerçekleştirilemedi."
            }
        }
    }

    // 4. Teams Flow
    fun createNewTeam(team: Team, onResult: (Result<Team>) -> Unit) {
        viewModelScope.launch {
            val result = createTeamUseCase(team)
            onResult(result)
        }
    }

    fun requestJoinTeam(teamId: String, onResult: (Result<Team>) -> Unit = {}) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val result = joinTeamUseCase(teamId, user.id)
            onResult(result)
        }
    }

    fun challengeTeam(teamId: String, text: String, onFinished: (String) -> Unit) {
        viewModelScope.launch {
            val result = challengeTeamUseCase(teamId, text)
            onFinished(
                result.exceptionOrNull()?.message
                    ?: "Meydan okuma isteği başarıyla kaptana iletildi!"
            )
        }
    }

    // 5. Reservation Flow
    fun confirmReservation(
        venueId: String,
        slotId: String,
        onSuccess: () -> Unit
    ) {
        _reservationStatus.value = ReservationUiState.Loading
        viewModelScope.launch {
            val result = createReservationUseCase(
                venueId = venueId,
                slotId = slotId
            )
            result.fold(
                onSuccess = {
                    _reservationStatus.value = ReservationUiState.Success(it)
                    onSuccess()
                },
                onFailure = {
                    _reservationStatus.value = ReservationUiState.Error(it.message ?: "Rezervasyon başarısız.")
                }
            )
        }
    }

    fun clearReservationStatus() {
        _reservationStatus.value = ReservationUiState.Idle
    }

    suspend fun getEventDetail(eventId: String): Event? = getEventByIdUseCase(eventId)

    suspend fun getTeamDetail(teamId: String): Team? = getTeamByIdUseCase(teamId)

    suspend fun getVenueDetail(venueId: String): Venue? = getVenueByIdUseCase(venueId)

    fun refreshAll() {
        viewModelScope.launch {
            appRepository.refresh()
            refreshProfileFeatures()
        }
    }

    fun refreshNearby(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            appRepository.refreshNearby(latitude, longitude)
        }
    }

    fun refreshProfileFeatures() {
        viewModelScope.launch {
            loadInvitations()
            loadVenueOwnerDashboard()
        }
    }

    fun loadInvitations() {
        viewModelScope.launch {
            getMyInvitationsUseCase().fold(
                onSuccess = { _eventInvitations.value = it },
                onFailure = { _profileFeedback.value = it.message ?: "Davetler alınamadı." }
            )
        }
    }

    fun acceptInvitation(invitationId: String) {
        viewModelScope.launch {
            acceptInvitationUseCase(invitationId).fold(
                onSuccess = { accepted ->
                    _eventInvitations.update { list -> list.map { if (it.id == accepted.id) accepted else it } }
                    _profileFeedback.value = "Davet kabul edildi."
                    refreshAll()
                },
                onFailure = { _profileFeedback.value = it.message ?: "Davet kabul edilemedi." }
            )
        }
    }

    fun declineInvitation(invitationId: String) {
        viewModelScope.launch {
            declineInvitationUseCase(invitationId).fold(
                onSuccess = { declined ->
                    _eventInvitations.update { list -> list.map { if (it.id == declined.id) declined else it } }
                    _profileFeedback.value = "Davet reddedildi."
                },
                onFailure = { _profileFeedback.value = it.message ?: "Davet reddedilemedi." }
            )
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val result = if (enabled) registerDeviceUseCase() else unregisterDeviceUseCase()
            result.fold(
                onSuccess = {
                    _notificationsEnabled.value = enabled
                    _profileFeedback.value = if (enabled) "Bildirimler bu cihaz için açıldı." else "Bildirimler bu cihaz için kapatıldı."
                },
                onFailure = {
                    _profileFeedback.value = it.message ?: "Bildirim tercihi güncellenemedi."
                }
            )
        }
    }

    fun ensureDeviceRegistered() {
        viewModelScope.launch {
            registerDeviceUseCase()
        }
    }

    private fun loadVenueOwnerDashboard() {
        val role = currentUser.value?.role ?: return
        if (role != "VenueOwner" && role != "Admin") {
            _venueOwnerDashboard.value = null
            return
        }

        viewModelScope.launch {
            getVenueOwnerDashboardUseCase().fold(
                onSuccess = { _venueOwnerDashboard.value = it },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan sahibi paneli alınamadı." }
            )
        }
    }

    fun clearProfileFeedback() {
        _profileFeedback.value = null
    }

    // Factory Class for explicit ViewModel creation in NavHost
    companion object {
        fun provideFactory(container: com.example.di.AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppViewModel(
                        appRepository = container.appRepository,
                        loginUseCase = container.loginUseCase,
                        registerUseCase = container.registerUseCase,
                        logoutUseCase = container.logoutUseCase,
                        registerDeviceUseCase = container.registerDeviceUseCase,
                        unregisterDeviceUseCase = container.unregisterDeviceUseCase,
                        getCurrentUserUseCase = container.getCurrentUserUseCase,
                        getEventsUseCase = container.getEventsUseCase,
                        getEventByIdUseCase = container.getEventByIdUseCase,
                        createEventUseCase = container.createEventUseCase,
                        joinEventUseCase = container.joinEventUseCase,
                        joinEventWaitlistUseCase = container.joinEventWaitlistUseCase,
                        leaveEventWaitlistUseCase = container.leaveEventWaitlistUseCase,
                        getMyInvitationsUseCase = container.getMyInvitationsUseCase,
                        acceptInvitationUseCase = container.acceptInvitationUseCase,
                        declineInvitationUseCase = container.declineInvitationUseCase,
                        getTeamsUseCase = container.getTeamsUseCase,
                        getTeamByIdUseCase = container.getTeamByIdUseCase,
                        createTeamUseCase = container.createTeamUseCase,
                        joinTeamUseCase = container.joinTeamUseCase,
                        challengeTeamUseCase = container.challengeTeamUseCase,
                        getVenuesUseCase = container.getVenuesUseCase,
                        getVenueByIdUseCase = container.getVenueByIdUseCase,
                        getReservationsUseCase = container.getReservationsUseCase,
                        createReservationUseCase = container.createReservationUseCase,
                        getVenueOwnerDashboardUseCase = container.getVenueOwnerDashboardUseCase
                    ) as T
                }
            }
    }
}

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val user: User) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

sealed class ReservationUiState {
    object Idle : ReservationUiState()
    object Loading : ReservationUiState()
    data class Success(val reservation: Reservation) : ReservationUiState()
    data class Error(val message: String) : ReservationUiState()
}
