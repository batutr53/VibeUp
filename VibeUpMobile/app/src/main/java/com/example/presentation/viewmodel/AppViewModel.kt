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
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getEventsUseCase: GetEventsUseCase,
    private val getEventByIdUseCase: GetEventByIdUseCase,
    private val createEventUseCase: CreateEventUseCase,
    private val joinEventUseCase: JoinEventUseCase,
    private val getTeamsUseCase: GetTeamsUseCase,
    private val getTeamByIdUseCase: GetTeamByIdUseCase,
    private val createTeamUseCase: CreateTeamUseCase,
    private val joinTeamUseCase: JoinTeamUseCase,
    private val challengeTeamUseCase: ChallengeTeamUseCase,
    private val getVenuesUseCase: GetVenuesUseCase,
    private val getVenueByIdUseCase: GetVenueByIdUseCase,
    private val getReservationsUseCase: GetReservationsUseCase,
    private val createReservationUseCase: CreateReservationUseCase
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
                _joinStatus.value = "Etkinliğe katılım sağlandı!"
            } else {
                _joinStatus.value = "Hata oluştu."
            }
        }
    }

    fun clearJoinStatus() {
        _joinStatus.value = null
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
        }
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
                        getCurrentUserUseCase = container.getCurrentUserUseCase,
                        getEventsUseCase = container.getEventsUseCase,
                        getEventByIdUseCase = container.getEventByIdUseCase,
                        createEventUseCase = container.createEventUseCase,
                        joinEventUseCase = container.joinEventUseCase,
                        getTeamsUseCase = container.getTeamsUseCase,
                        getTeamByIdUseCase = container.getTeamByIdUseCase,
                        createTeamUseCase = container.createTeamUseCase,
                        joinTeamUseCase = container.joinTeamUseCase,
                        challengeTeamUseCase = container.challengeTeamUseCase,
                        getVenuesUseCase = container.getVenuesUseCase,
                        getVenueByIdUseCase = container.getVenueByIdUseCase,
                        getReservationsUseCase = container.getReservationsUseCase,
                        createReservationUseCase = container.createReservationUseCase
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
