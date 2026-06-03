package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.usecase.*
import com.example.presentation.navigation.Screen
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.example.notifications.NotificationRefreshBus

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
    private val updateEventCoverUseCase: UpdateEventCoverUseCase,
    private val joinEventUseCase: JoinEventUseCase,
    private val joinEventWaitlistUseCase: JoinEventWaitlistUseCase,
    private val leaveEventWaitlistUseCase: LeaveEventWaitlistUseCase,
    private val searchUsersUseCase: SearchUsersUseCase,
    private val getMyInvitationsUseCase: GetMyInvitationsUseCase,
    private val inviteToEventUseCase: InviteToEventUseCase,
    private val inviteUsersToEventUseCase: InviteUsersToEventUseCase,
    private val createEventShareLinkUseCase: CreateEventShareLinkUseCase,
    private val acceptInvitationUseCase: AcceptInvitationUseCase,
    private val declineInvitationUseCase: DeclineInvitationUseCase,
    private val cancelInvitationUseCase: CancelInvitationUseCase,
    private val getTeamsUseCase: GetTeamsUseCase,
    private val getTeamByIdUseCase: GetTeamByIdUseCase,
    private val createTeamUseCase: CreateTeamUseCase,
    private val joinTeamUseCase: JoinTeamUseCase,
    private val challengeTeamUseCase: ChallengeTeamUseCase,
    private val getVenuesUseCase: GetVenuesUseCase,
    private val getVenueByIdUseCase: GetVenueByIdUseCase,
    private val getReservationsUseCase: GetReservationsUseCase,
    private val createReservationUseCase: CreateReservationUseCase,
    private val createVenueUseCase: CreateVenueUseCase,
    private val uploadVenueOwnershipProofUseCase: UploadVenueOwnershipProofUseCase,
    private val getAdminVenuesUseCase: GetAdminVenuesUseCase,
    private val approveAdminVenueUseCase: ApproveAdminVenueUseCase,
    private val rejectAdminVenueUseCase: RejectAdminVenueUseCase,
    private val getVenueOwnerDashboardUseCase: GetVenueOwnerDashboardUseCase,
    private val getVenueOwnerReservationsUseCase: GetVenueOwnerReservationsUseCase,
    private val getVenueOwnerCalendarUseCase: GetVenueOwnerCalendarUseCase,
    private val getVenueOwnerSlotsUseCase: GetVenueOwnerSlotsUseCase,
    private val createVenueOwnerSlotUseCase: CreateVenueOwnerSlotUseCase,
    private val setVenueOwnerSlotAvailabilityUseCase: SetVenueOwnerSlotAvailabilityUseCase,
    private val cancelVenueOwnerReservationUseCase: CancelVenueOwnerReservationUseCase,
    private val collectVenueOwnerRemainingPaymentUseCase: CollectVenueOwnerRemainingPaymentUseCase,
    private val completeVenueOwnerReservationUseCase: CompleteVenueOwnerReservationUseCase,
    private val markVenueOwnerReservationNoShowUseCase: MarkVenueOwnerReservationNoShowUseCase,
    private val manualRefundVenueOwnerReservationUseCase: ManualRefundVenueOwnerReservationUseCase
) : ViewModel() {
    fun runAsync(block: suspend () -> Unit) { viewModelScope.launch { block() } }

    init {
        viewModelScope.launch {
            NotificationRefreshBus.events.collect {
                appRepository.refreshNotificationSummary()
                appRepository.refreshNotifications()
            }
        }
    }

    // Global Reactive States matching Domain flows
    val currentUser = getCurrentUserUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val events = getEventsUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val teams = getTeamsUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val venues = getVenuesUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val categories = appRepository.categoriesState.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reservations = getReservationsUseCase().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val socialFeed = appRepository.socialFeedState.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val socialFeedLoading = appRepository.socialFeedLoadingState.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val socialFeedHasNextPage = appRepository.socialFeedHasNextPageState.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val stories = appRepository.storiesState.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val storyFeedGroups = appRepository.storyFeedGroupsState.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val activeStoryGroup = appRepository.activeStoryGroupState.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val clubs = appRepository.clubsState.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val notifications = appRepository.notificationsState.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val notificationSummary = appRepository.notificationSummaryState.stateIn(viewModelScope, SharingStarted.Eagerly, NotificationSummary())
    val notificationPreferences = appRepository.notificationPreferencesState.stateIn(viewModelScope, SharingStarted.Eagerly, NotificationPreferences())
    val hasMoreNotifications = appRepository.hasMoreNotificationsState.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // UI Local state indicators
    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _joinStatus = MutableStateFlow<String?>(null) // feedback messages
    val joinStatus: StateFlow<String?> = _joinStatus.asStateFlow()

    private val _reservationStatus = MutableStateFlow<ReservationUiState>(ReservationUiState.Idle)
    val reservationStatus: StateFlow<ReservationUiState> = _reservationStatus.asStateFlow()
    private val _reservationDetailState = MutableStateFlow<ReservationDetailUiState>(ReservationDetailUiState.Loading)
    val reservationDetailState: StateFlow<ReservationDetailUiState> = _reservationDetailState.asStateFlow()

    private val _eventInvitations = MutableStateFlow<List<EventInvitation>>(emptyList())
    val eventInvitations: StateFlow<List<EventInvitation>> = _eventInvitations.asStateFlow()

    private val _inviteCandidates = MutableStateFlow<List<User>>(emptyList())
    val inviteCandidates: StateFlow<List<User>> = _inviteCandidates.asStateFlow()

    private val _isSearchingInviteCandidates = MutableStateFlow(false)
    val isSearchingInviteCandidates: StateFlow<Boolean> = _isSearchingInviteCandidates.asStateFlow()

    private val _inviteFeedback = MutableStateFlow<String?>(null)
    val inviteFeedback: StateFlow<String?> = _inviteFeedback.asStateFlow()

    private val _isSendingInvite = MutableStateFlow(false)
    val isSendingInvite: StateFlow<Boolean> = _isSendingInvite.asStateFlow()

    private val _venueOwnerDashboard = MutableStateFlow<VenueOwnerDashboard?>(null)
    val venueOwnerDashboard: StateFlow<VenueOwnerDashboard?> = _venueOwnerDashboard.asStateFlow()

    private val _venueOwnerReservations = MutableStateFlow<List<VenueOwnerReservationOperation>>(emptyList())
    val venueOwnerReservations: StateFlow<List<VenueOwnerReservationOperation>> = _venueOwnerReservations.asStateFlow()

    private val _venueOwnerCalendar = MutableStateFlow<List<VenueOwnerCalendarDay>>(emptyList())
    val venueOwnerCalendar: StateFlow<List<VenueOwnerCalendarDay>> = _venueOwnerCalendar.asStateFlow()

    private val _venueOwnerSlots = MutableStateFlow<List<VenueSlot>>(emptyList())
    val venueOwnerSlots: StateFlow<List<VenueSlot>> = _venueOwnerSlots.asStateFlow()

    private val _selectedOwnerVenueId = MutableStateFlow<String?>(null)
    val selectedOwnerVenueId: StateFlow<String?> = _selectedOwnerVenueId.asStateFlow()
    private val _adminVenueReviews = MutableStateFlow<List<Venue>>(emptyList())
    val adminVenueReviews: StateFlow<List<Venue>> = _adminVenueReviews.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _badges = MutableStateFlow<List<Badge>>(emptyList())
    val badges: StateFlow<List<Badge>> = _badges.asStateFlow()

    private val _gamificationSummary = MutableStateFlow<GamificationSummary?>(null)
    val gamificationSummary: StateFlow<GamificationSummary?> = _gamificationSummary.asStateFlow()

    private val _gamificationLoading = MutableStateFlow(false)
    val gamificationLoading: StateFlow<Boolean> = _gamificationLoading.asStateFlow()

    private val _profileFeedback = MutableStateFlow<String?>(null)
    val profileFeedback: StateFlow<String?> = _profileFeedback.asStateFlow()

    // 1. Splash check
    fun checkSession(onNavigate: (Boolean) -> Unit) {
        viewModelScope.launch {
            kotlinx.coroutines.delay(1200) // sleek cinematic splash feel
            val (rememberMe, _) = appRepository.getRememberMeSettings()
            val hasSession = appRepository.hasActiveSession()
            if (hasSession && rememberMe) {
                onNavigate(true)
            } else {
                if (hasSession) {
                    logoutUseCase()
                }
                onNavigate(false)
            }
        }
    }

    suspend fun loadRememberMeLogin(): Pair<Boolean, String?> {
        return appRepository.getRememberMeSettings()
    }

    // 2. Auth Flow
    fun loginUser(
        emailOrPhone: String,
        password: String,
        rememberMe: Boolean,
        onSuccess: () -> Unit
    ) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = loginUseCase(emailOrPhone, password, rememberMe)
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

    fun registerUser(firstName: String, lastName: String, email: String, phone: String, password: String, confirmPassword: String, acceptTerms: Boolean, onSuccess: () -> Unit) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = registerUseCase(firstName, lastName, email, phone, password, confirmPassword, acceptTerms)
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

    fun verifyRegisterCode(emailOrPhone: String, code: String, onSuccess: () -> Unit) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = appRepository.verifyCode(emailOrPhone, code)
            result.fold(
                onSuccess = {
                    _authState.value = AuthUiState.Success(it)
                    onSuccess()
                },
                onFailure = { _authState.value = AuthUiState.Error(it.message ?: "Kod doğrulanamadı.") }
            )
        }
    }

    fun resendRegisterCode(emailOrPhone: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.resendCode(emailOrPhone))
        }
    }

    fun checkUsername(username: String, onResult: (Result<Boolean>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.checkUsername(username))
        }
    }

    fun updateOnboardingBasicProfile(username: String, birthDate: String, city: String, district: String?, avatarUrl: String? = null, onResult: (Result<User>) -> Unit) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = appRepository.updateBasicProfile(username, birthDate, city, district, avatarUrl = avatarUrl)
            result.fold(
                onSuccess = {
                    _authState.value = AuthUiState.Success(it)
                    onResult(Result.success(it))
                },
                onFailure = {
                    _authState.value = AuthUiState.Error(it.message ?: "Profil güncellenemedi.")
                    onResult(Result.failure(it))
                }
            )
        }
    }

    fun uploadOnboardingAvatar(byteArray: ByteArray, fileName: String, onResult: (Result<User>) -> Unit) {
        viewModelScope.launch {
            val result = appRepository.updateAvatar(byteArray, fileName)
            result.onFailure { _profileFeedback.value = it.message ?: "Profil fotoğrafı yüklenemedi." }
            onResult(result)
        }
    }

    fun uploadCover(byteArray: ByteArray, fileName: String, onResult: (Result<User>) -> Unit) {
        viewModelScope.launch {
            val result = appRepository.updateCover(byteArray, fileName)
            result.onFailure { _profileFeedback.value = it.message ?: "Kapak fotoğrafı yüklenemedi." }
            onResult(result)
        }
    }

    fun updateOnboardingInterests(interests: List<String>, onResult: (Result<User>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.updateOnboardingInterests(interests, interests))
        }
    }

    fun updateOnboardingPreferences(purposes: List<String>, onResult: (Result<User>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.updateOnboardingPreferences(purposes))
        }
    }

    fun saveProfileCompletion(
        username: String,
        birthDate: String,
        city: String,
        district: String?,
        bio: String,
        interests: List<String>,
        purposePreferences: List<String>,
        avatarUrl: String?,
        onResult: (Result<User>) -> Unit
    ) {
        viewModelScope.launch {
            val basicResult = appRepository.updateBasicProfile(
                username = username,
                birthDate = birthDate,
                city = city,
                district = district,
                avatarUrl = avatarUrl?.ifBlank { null },
                bio = bio.ifBlank { null }
            )
            if (basicResult.isFailure) {
                _profileFeedback.value = basicResult.exceptionOrNull()?.message ?: "Profil bilgileri kaydedilemedi."
                onResult(basicResult)
                return@launch
            }

            val interestsResult = appRepository.updateOnboardingInterests(interests, interests)
            if (interestsResult.isFailure) {
                _profileFeedback.value = interestsResult.exceptionOrNull()?.message ?: "İlgi alanları kaydedilemedi."
                onResult(interestsResult)
                return@launch
            }

            val preferencesResult = appRepository.updateOnboardingPreferences(purposePreferences)
            if (preferencesResult.isFailure) {
                _profileFeedback.value = preferencesResult.exceptionOrNull()?.message ?: "Hedeflerin kaydedilemedi."
                onResult(preferencesResult)
                return@launch
            }

            appRepository.completeOnboarding(true)
            _profileFeedback.value = "Profilin güncellendi."
            onResult(preferencesResult)
        }
    }

    fun completeOnboarding(onSuccess: () -> Unit) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = appRepository.completeOnboarding(true)
            result.fold(
                onSuccess = {
                    _authState.value = AuthUiState.Idle
                    viewModelScope.launch { registerDeviceUseCase() }
                    refreshProfileFeatures()
                    onSuccess()
                },
                onFailure = { _authState.value = AuthUiState.Error(it.message ?: "Onboarding tamamlanamadı.") }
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
    private val _lastPaywall = MutableStateFlow<PaywallInfo?>(null)
    val lastPaywall: StateFlow<PaywallInfo?> = _lastPaywall.asStateFlow()

    fun clearPaywall() {
        _lastPaywall.value = null
    }

    suspend fun getPremiumSummary(): Result<PremiumSummary> = appRepository.getPremiumSummary()

    fun loadPremiumSummary(onResult: (Result<PremiumSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(getPremiumSummary())
        }
    }

    suspend fun getRouteEventAccess(): Result<RouteEventAccess> = appRepository.getRouteEventAccess()

    fun loadRouteEventAccess(onResult: (Result<RouteEventAccess>) -> Unit) {
        viewModelScope.launch {
            onResult(getRouteEventAccess())
        }
    }

    fun mockSubscribe(planCode: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            appRepository.mockSubscribe(planCode).fold(
                onSuccess = {
                    clearPaywall()
                    onResult(Result.success(Unit))
                },
                onFailure = { onResult(Result.failure(it)) }
            )
        }
    }

    fun loadEventOrganizerPremium(eventId: String, onResult: (Result<EventOrganizerPremiumCapabilities>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.getEventOrganizerPremium(eventId))
        }
    }

    fun loadEventAdvancedStats(eventId: String, onResult: (Result<EventAdvancedStats>) -> Unit) {
        viewModelScope.launch {
            val result = appRepository.getEventAdvancedStats(eventId)
            _lastPaywall.value = appRepository.lastPaywall
            onResult(result)
        }
    }

    fun createNewEvent(
        event: Event,
        motorRideDetail: CreateMotorRideDetail? = null,
        footActivityDetail: CreateFootActivityDetail? = null,
        onResult: (Result<Event>) -> Unit
    ) {
        viewModelScope.launch {
            val result = createEventUseCase(event, motorRideDetail, footActivityDetail)
            _lastPaywall.value = appRepository.lastPaywall
            onResult(result)
        }
    }

    fun joinFootActivityProfile(eventId: String, request: JoinFootActivityRequest, onResult: (Result<FootActivityParticipantProfile>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.joinFootActivityProfile(eventId, request))
        }
    }

    fun startFootActivityBriefing(eventId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.startFootActivityBriefing(eventId))
        }
    }

    fun startFootActivity(eventId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.startFootActivity(eventId))
        }
    }

    fun completeFootActivity(eventId: String, force: Boolean = false, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.completeFootActivity(eventId, force))
        }
    }

    fun sendFootActivityLocationPing(
        eventId: String,
        latitude: Double,
        longitude: Double,
        speedKmh: Double? = null,
        accuracyMeters: Double? = null,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            onResult(appRepository.sendFootActivityLocationPing(eventId, latitude, longitude, speedKmh, accuracyMeters))
        }
    }

    fun sendFootActivityGeofenceEvent(
        eventId: String,
        eventType: String,
        restStopId: String?,
        latitude: Double,
        longitude: Double,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            onResult(appRepository.sendFootActivityGeofenceEvent(eventId, eventType, restStopId, latitude, longitude))
        }
    }

    fun getFootActivityLiveStatus(eventId: String, onResult: (Result<FootActivityLiveStatus>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.getFootActivityLiveStatus(eventId))
        }
    }

    fun getFootActivityCompletionSummary(eventId: String, onResult: (Result<CompletionSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.getFootActivityCompletionSummary(eventId))
        }
    }

    fun joinMotorRideProfile(eventId: String, request: JoinMotorRideRequest, onResult: (Result<MotorRideParticipantProfile>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.joinMotorRideProfile(eventId, request))
        }
    }

    fun startMotorRideBriefing(eventId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.startMotorRideBriefing(eventId))
        }
    }

    fun startMotorRide(eventId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.startMotorRide(eventId))
        }
    }

    fun completeMotorRide(eventId: String, force: Boolean = false, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.completeMotorRide(eventId, force))
        }
    }

    fun sendMotorRideLocationPing(
        eventId: String,
        latitude: Double,
        longitude: Double,
        speedKmh: Double? = null,
        accuracyMeters: Double? = null,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            onResult(appRepository.sendMotorRideLocationPing(eventId, latitude, longitude, speedKmh, accuracyMeters))
        }
    }

    fun sendMotorRideGeofenceEvent(
        eventId: String,
        eventType: String,
        restStopId: String?,
        latitude: Double,
        longitude: Double,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            onResult(appRepository.sendMotorRideGeofenceEvent(eventId, eventType, restStopId, latitude, longitude))
        }
    }

    fun getMotorRideLiveStatus(eventId: String, onResult: (Result<LiveStatus>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.getMotorRideLiveStatus(eventId))
        }
    }

    fun getMotorRideCompletionSummary(eventId: String, onResult: (Result<CompletionSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.getMotorRideCompletionSummary(eventId))
        }
    }

    fun updateEventCover(eventId: String, byteArray: ByteArray, fileName: String, onResult: (Result<Event>) -> Unit) {
        viewModelScope.launch {
            val result = updateEventCoverUseCase(eventId, byteArray, fileName)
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

    fun approveEventParticipant(eventId: String, participantId: String, onResult: (Result<Event>) -> Unit = {}) {
        viewModelScope.launch {
            val result = appRepository.approveEventParticipant(eventId, participantId)
            _joinStatus.value = result.fold(
                onSuccess = { "Katılımcı onaylandı." },
                onFailure = { it.message ?: "Katılımcı onaylanamadı." }
            )
            onResult(result)
        }
    }

    fun rejectEventParticipant(eventId: String, participantId: String, onResult: (Result<Event>) -> Unit = {}) {
        viewModelScope.launch {
            val result = appRepository.rejectEventParticipant(eventId, participantId)
            _joinStatus.value = result.fold(
                onSuccess = { "Katılımcı reddedildi." },
                onFailure = { it.message ?: "Katılımcı reddedilemedi." }
            )
            onResult(result)
        }
    }

    fun performEventQrCheckIn(eventId: String, participantUserId: String, onResult: (Result<Event>) -> Unit = {}) {
        viewModelScope.launch {
            val result = appRepository.performEventQrCheckIn(eventId, participantUserId)
            _joinStatus.value = result.fold(
                onSuccess = { "Check-in tamamlandı." },
                onFailure = { it.message ?: "Check-in tamamlanamadı." }
            )
            onResult(result)
        }
    }

    fun generateEventAiContent(eventId: String, prompt: String, mode: String = "announcement", onResult: (Result<String>) -> Unit = {}) {
        viewModelScope.launch {
            val result = appRepository.generateEventAiContent(eventId, prompt, mode)
            _lastPaywall.value = appRepository.lastPaywall
            onResult(result)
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

    fun searchInviteCandidates(query: String) {
        val normalized = query.trim()
        if (normalized.length < 2) {
            _inviteCandidates.value = emptyList()
            _isSearchingInviteCandidates.value = false
            return
        }

        viewModelScope.launch {
            _isSearchingInviteCandidates.value = true
            searchUsersUseCase(normalized).fold(
                onSuccess = { users ->
                    _inviteCandidates.value = users
                    _isSearchingInviteCandidates.value = false
                },
                onFailure = {
                    _inviteCandidates.value = emptyList()
                    _isSearchingInviteCandidates.value = false
                    _inviteFeedback.value = it.message ?: "Kullanıcılar aranamadı."
                }
            )
        }
    }

    fun clearInviteCandidates() {
        _inviteCandidates.value = emptyList()
        _isSearchingInviteCandidates.value = false
    }

    fun sendEventInvitation(eventId: String, invitedUserId: String, message: String?, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSendingInvite.value = true
            inviteToEventUseCase(eventId, invitedUserId, message?.takeIf { it.isNotBlank() }).fold(
                onSuccess = { invitation ->
                    _isSendingInvite.value = false
                    _inviteFeedback.value = "${invitation.invitedUserName ?: "Kullanıcı"} için davet gönderildi."
                    onSuccess()
                },
                onFailure = {
                    _isSendingInvite.value = false
                    _inviteFeedback.value = it.message ?: "Davet gönderilemedi."
                }
            )
        }
    }

    fun sendEventInvitations(eventId: String, userIds: List<String>, message: String?, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSendingInvite.value = true
            inviteUsersToEventUseCase(eventId, userIds, message?.takeIf { it.isNotBlank() }).fold(
                onSuccess = { invitations ->
                    _isSendingInvite.value = false
                    _inviteFeedback.value = "${invitations.size} davet gönderildi."
                    onSuccess()
                },
                onFailure = {
                    _isSendingInvite.value = false
                    _inviteFeedback.value = it.message ?: "Davetler gönderilemedi."
                }
            )
        }
    }

    fun createEventShareLink(eventId: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            createEventShareLinkUseCase(eventId).fold(
                onSuccess = { link ->
                    _inviteFeedback.value = "Paylaşım linki hazır."
                    onResult(Result.success(link.shareText))
                },
                onFailure = {
                    onResult(Result.failure(it))
                    _inviteFeedback.value = it.message ?: "Paylaşım linki oluşturulamadı."
                }
            )
        }
    }

    fun clearInviteFeedback() {
        _inviteFeedback.value = null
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

    fun reserveVenueForEvent(
        venueId: String,
        slotId: String,
        eventId: String,
        onResult: (Result<Reservation>) -> Unit
    ) {
        viewModelScope.launch {
            val result = createReservationUseCase(
                venueId = venueId,
                slotId = slotId,
                eventId = eventId
            )
            onResult(result)
        }
    }

    fun clearReservationStatus() {
        _reservationStatus.value = ReservationUiState.Idle
    }

    fun loadReservationDetail(reservationId: String) {
        _reservationDetailState.value = ReservationDetailUiState.Loading
        viewModelScope.launch {
            appRepository.getReservationDetail(reservationId).fold(
                onSuccess = { _reservationDetailState.value = ReservationDetailUiState.Success(it) },
                onFailure = { _reservationDetailState.value = ReservationDetailUiState.Error(it.message ?: "Rezervasyon detayi alinamadi.") }
            )
        }
    }

    fun cancelReservationFromDetail(reservationId: String) {
        viewModelScope.launch {
            appRepository.cancelReservation(reservationId).fold(
                onSuccess = { loadReservationDetail(reservationId) },
                onFailure = { _reservationDetailState.value = ReservationDetailUiState.Error(it.message ?: "Rezervasyon iptal edilemedi.") }
            )
        }
    }

    fun runOwnerReservationAction(reservationId: String, action: String, amount: Double? = null) {
        viewModelScope.launch {
            val result = when (action) {
                "collect" -> appRepository.collectVenueOwnerRemainingPayment(reservationId)
                "complete" -> appRepository.completeVenueOwnerReservation(reservationId)
                "noshow" -> appRepository.markVenueOwnerReservationNoShow(reservationId, null)
                "refund" -> appRepository.manualRefundVenueOwnerReservation(reservationId, amount ?: 0.0, null)
                "cancel" -> appRepository.cancelVenueOwnerReservation(reservationId, null)
                else -> Result.failure(Exception("Gecersiz rezervasyon islemi."))
            }
            result.fold(
                onSuccess = { loadReservationDetail(reservationId) },
                onFailure = { _reservationDetailState.value = ReservationDetailUiState.Error(it.message ?: "Rezervasyon islemi tamamlanamadi.") }
            )
        }
    }

    suspend fun getEventDetail(eventId: String): Event? = getEventByIdUseCase(eventId)

    suspend fun getTeamDetail(teamId: String): Team? = getTeamByIdUseCase(teamId)

    suspend fun getVenueDetail(venueId: String): Venue? = getVenueByIdUseCase(venueId)

    suspend fun getVenueAvailability(venueId: String, date: String): List<VenueSlot> =
        appRepository.getVenueAvailability(venueId, date).getOrDefault(emptyList())

    suspend fun getVenueReviews(venueId: String): List<Review> =
        when (val result = appRepository.getVenueReviews(venueId)) {
            is com.example.domain.repository.NetworkResult.Success -> result.data
            else -> emptyList()
        }

    fun refreshAll() {
        viewModelScope.launch {
            appRepository.refresh()
            refreshProfileFeatures()
            appRepository.refreshSocial()
        }
    }

    fun refreshForRoute(routeKey: String) {
        viewModelScope.launch {
            when (routeKey) {
                Screen.Home.route -> {
                    appRepository.refresh()
                    refreshProfileFeatures()
                    appRepository.refreshSocial()
                    refreshClubs()
                }
                Screen.Discover.route, Screen.Venues.route -> appRepository.refresh()
                Screen.SocialFeed.route -> appRepository.refreshSocial()
                Screen.Profile.route -> refreshProfileFeatures()
                Screen.Chats.route -> Unit
                else -> Unit
            }
        }
    }

    fun refreshSocial() {
        viewModelScope.launch {
            appRepository.refreshSocial()
        }
    }

    fun loadMoreSocialFeed() {
        viewModelScope.launch {
            appRepository.loadMoreSocialFeed()
        }
    }

    suspend fun getSocialFeed(scope: String, page: Int = 1, pageSize: Int = 20, sort: String = "personalized", category: String? = null, city: String? = null): Result<List<SocialPost>> =
        appRepository.getSocialFeed(scope, page, pageSize, sort, category, city)

    suspend fun getUserPosts(userId: String, page: Int = 1, pageSize: Int = 30): Result<List<SocialPost>> =
        appRepository.getUserPosts(userId, page, pageSize)

    fun refreshClubs() {
        viewModelScope.launch {
            appRepository.refreshClubs()
        }
    }

    fun loadClubDetail(clubId: String, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.getClubById(clubId))
        }
    }

    fun createClub(name: String, description: String, visibility: String = "Public", onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            val result = appRepository.createClub(name, description, visibility)
            _lastPaywall.value = appRepository.lastPaywall
            onResult(result)
        }
    }

    fun toggleClubFollow(club: Club, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.followClub(club.id, !club.isFollowedByCurrentUser))
        }
    }

    fun requestClubMembership(clubId: String, message: String? = null, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.requestClubMembership(clubId, message))
        }
    }

    fun loadClubJoinRequests(clubId: String, onResult: (Result<List<com.example.domain.model.ClubJoinRequest>>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.getClubJoinRequests(clubId))
        }
    }

    fun approveClubJoinRequest(clubId: String, requestId: String, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.approveClubJoinRequest(clubId, requestId))
        }
    }

    fun rejectClubJoinRequest(clubId: String, requestId: String, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.rejectClubJoinRequest(clubId, requestId))
        }
    }

    fun startTrPosPremiumPayment(planCode:String,billingPeriod:String,cardHolder:String,cardNumber:String,expMonth:String,expYear:String,cv2:String,onResult:(Result<String>)->Unit){
        viewModelScope.launch{onResult(appRepository.startTrPosPremiumPayment(planCode,billingPeriod,cardHolder,cardNumber,expMonth,expYear,cv2))}
    }

    fun toggleClubFavorite(club: Club, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.setClubFavorite(club.id, !club.isFavoriteByCurrentUser))
        }
    }

    suspend fun getFavorites() = appRepository.getFavorites()
    suspend fun getTrustScore() = appRepository.getTrustScore()
    suspend fun getConnectionSuggestions() = appRepository.getConnectionSuggestions()
    suspend fun getPostEventConnections() = appRepository.getPostEventConnections()
    suspend fun createClubPoll(clubId: String, question: String, options: List<String>) = appRepository.createClubPoll(clubId, question, options)
    suspend fun voteClubPoll(clubId: String, pollId: String, optionId: String) = appRepository.voteClubPoll(clubId, pollId, optionId)
    suspend fun addClubAlbumItem(clubId: String, media: SocialMediaUpload, caption: String) = appRepository.addClubAlbumItem(clubId, media, caption)
    suspend fun createTrustScoreAppeal(reason: String) = appRepository.createTrustScoreAppeal(reason)
    suspend fun getClubCalendar(clubId: String, year: Int, month: Int) = appRepository.getClubCalendar(clubId, year, month)
    suspend fun updateClubEventSeries(clubId: String, recurrenceGroupId: String, title: String) = appRepository.updateClubEventSeries(clubId, recurrenceGroupId, title)
    suspend fun cancelClubEventSeries(clubId: String, recurrenceGroupId: String) = appRepository.cancelClubEventSeries(clubId, recurrenceGroupId)

    fun toggleVenueFavorite(venue: Venue, onResult: (Result<Venue>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.setVenueFavorite(venue.id, !venue.isFavoriteByCurrentUser))
        }
    }

    fun checkInReservation(reservationId: String, entryCode: String) {
        viewModelScope.launch {
            appRepository.checkInVenueOwnerReservation(reservationId, entryCode).fold(
                onSuccess = {
                    _profileFeedback.value = "Saha girisi dogrulandi."
                    loadReservationDetail(reservationId)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Giris kodu dogrulanamadi." }
            )
        }
    }

    fun reviewCompletedReservation(reservationId: String, venueId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            when (val result = appRepository.createReview(null, venueId, null, reservationId, rating, comment)) {
                is com.example.domain.repository.NetworkResult.Success -> {
                    _profileFeedback.value = "Saha degerlendirmeniz kaydedildi."
                    loadReservationDetail(reservationId)
                }
                is com.example.domain.repository.NetworkResult.Error -> _profileFeedback.value = result.message
                com.example.domain.repository.NetworkResult.Loading -> Unit
            }
        }
    }

    fun updateClubMemberRole(clubId: String, userId: String, role: String, canManageMembers: Boolean? = null, canManageEvents: Boolean? = null, canSendAnnouncements: Boolean? = null, canViewAnalytics: Boolean? = null, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.updateClubMemberRole(clubId, userId, role, canManageMembers, canManageEvents, canSendAnnouncements, canViewAnalytics))
        }
    }

    fun sendClubEventReminder(clubId: String, eventId: String, message: String? = null, onResult: (Result<Int>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.sendClubEventReminder(clubId, eventId, message))
        }
    }

    fun removeClubMember(clubId: String, userId: String, onResult: (Result<Club>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.removeClubMember(clubId, userId))
        }
    }

    fun refreshNotifications(category: String? = null, unreadOnly: Boolean? = null) {
        viewModelScope.launch {
            appRepository.refreshNotifications(category, unreadOnly)
            appRepository.refreshNotificationSummary()
            appRepository.refreshNotificationPreferences()
        }
    }

    fun markNotificationAsRead(notificationId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.markNotificationAsRead(notificationId))
        }
    }

    fun loadMoreNotifications(onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.loadMoreNotifications())
        }
    }

    fun markAllNotificationsAsRead(category: String? = null, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.markAllNotificationsAsRead(category))
        }
    }

    fun deleteNotification(notificationId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.deleteNotification(notificationId))
        }
    }

    fun deleteAllNotifications(category: String? = null, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.deleteAllNotifications(category))
        }
    }

    fun deleteNotificationGroup(notificationIds: List<String>, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            for (id in notificationIds) {
                val result = appRepository.deleteNotification(id)
                if (result.isFailure) {
                    onResult(result)
                    return@launch
                }
            }
            onResult(Result.success(Unit))
        }
    }

    suspend fun searchUsers(query: String): Result<List<User>> = appRepository.searchUsers(query)

    suspend fun getFollowers(userId: String): Result<List<SocialConnection>> = appRepository.getFollowers(userId)

    suspend fun getFollowing(userId: String): Result<List<SocialConnection>> = appRepository.getFollowing(userId)

    fun updateNotificationPreferences(preferences: NotificationPreferences, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.updateNotificationPreferences(preferences))
        }
    }

    fun updateNotificationTypeMute(type: String, isMuted: Boolean, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.updateNotificationTypeMute(type, isMuted))
        }
    }

    fun createComplaint(targetType: String, targetId: String, reason: String, description: String, onResult: (Result<Complaint>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.createComplaint(targetType, targetId, reason, description))
        }
    }

    suspend fun uploadSocialMedia(byteArray: ByteArray, fileName: String, contentType: String): Result<SocialMediaUpload> =
        appRepository.uploadSocialMedia(byteArray, fileName, contentType)

    fun createPost(text: String, visibility: String = "Public", media: List<SocialMediaUpload> = emptyList(), onResult: (Result<SocialPost>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.createPost(text, visibility, media))
        }
    }

    fun updatePost(postId: String, text: String, visibility: String, onResult: (Result<SocialPost>) -> Unit = {}) {
        viewModelScope.launch { onResult(appRepository.updatePost(postId, text, visibility)) }
    }

    fun deletePost(postId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch { onResult(appRepository.deletePost(postId)) }
    }

    fun createStory(text: String, visibility: String = "Public", media: SocialMediaUpload? = null, onResult: (Result<Story>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.createStory(text, visibility, media))
        }
    }

    fun updatePrivacy(user: User, onResult: (Result<User>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.updatePrivacy(user))
        }
    }

    fun togglePostLike(post: SocialPost) {
        viewModelScope.launch {
            appRepository.likePost(post.id, !post.isLikedByCurrentUser)
        }
    }

    fun togglePostSave(post: SocialPost, onResult: (Result<SocialPost>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.savePost(post.id, !post.isSavedByCurrentUser))
        }
    }

    suspend fun getPostById(postId: String): Result<SocialPost> = appRepository.getPostById(postId)

    suspend fun getPostComments(postId: String): Result<List<PostComment>> = appRepository.getPostComments(postId)

    suspend fun getPostLikes(postId: String): Result<List<PostLikeUser>> = appRepository.getPostLikes(postId)

    fun commentPost(postId: String, text: String, parentCommentId: String? = null, onResult: (Result<PostComment>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.commentPost(postId, text, parentCommentId))
        }
    }

    suspend fun getStoryById(storyId: String): Result<Story> = appRepository.getStoryById(storyId)

    fun viewStory(storyId: String, onResult: (Result<Story>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.viewStory(storyId))
        }
    }

    fun reactStory(storyId: String, type: String, onResult: (Result<Story>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.reactStory(storyId, type))
        }
    }

    fun replyStory(storyId: String, text: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.replyStory(storyId, text))
        }
    }

    fun setActiveStoryGroup(group: StoryFeedGroup?) {
        appRepository.setActiveStoryGroup(group)
    }

    fun deleteStory(storyId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.deleteStory(storyId))
        }
    }

    fun getStoryViewers(storyId: String, onResult: (Result<List<StoryViewerItem>>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.getStoryViewers(storyId))
        }
    }

    suspend fun getUserStories(userId: String): Result<List<Story>> = appRepository.getUserStories(userId)

    suspend fun openUserStories(userId: String): Result<String?> {
        return getUserStories(userId).map { stories ->
            if (stories.isEmpty()) return@map null
            val first = stories.first()
            setActiveStoryGroup(
                StoryFeedGroup(
                    userId = userId,
                    username = first.authorUsername.orEmpty(),
                    fullName = first.authorFullName,
                    profileImageUrl = first.authorAvatarUrl,
                    hasUnviewedStory = stories.any { !it.isViewedByCurrentUser },
                    storyCount = stories.size,
                    stories = stories
                )
            )
            first.id
        }
    }

    suspend fun getFollowRequests(): Result<List<FollowRequest>> = appRepository.getFollowRequests()

    fun acceptFollowRequest(requestId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.acceptFollowRequest(requestId))
        }
    }

    fun rejectFollowRequest(requestId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.rejectFollowRequest(requestId))
        }
    }

    suspend fun getBlockedUsers(): Result<List<User>> = appRepository.getBlockedUsers()

    fun unblockUser(userId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.unblockUser(userId))
        }
    }

    fun openDirectChat(userId: String, onResult: (Result<ChatRoomDetail>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.getOrCreateDirectChat(userId))
        }
    }

    suspend fun getUserProfile(userId: String): Result<User> = appRepository.getUserById(userId)

    suspend fun getProfileDetail(userId: String): Result<ProfileDetail> = appRepository.getProfileDetail(userId)

    suspend fun getProfileDetailByUsername(username: String): Result<ProfileDetail> = appRepository.getProfileDetailByUsername(username)

    suspend fun getMyProfileDetail(): Result<ProfileDetail> = appRepository.getMyProfileDetail()

    suspend fun getProfileEvents(userId: String): Result<ProfileEventsSection> = appRepository.getProfileEvents(userId)

    suspend fun getProfileClubs(userId: String): Result<List<Club>> = appRepository.getProfileClubs(userId)

    suspend fun getProfileBadges(userId: String): Result<List<Badge>> = appRepository.getProfileBadges(userId)

    suspend fun getProfileCompletion(): Result<ProfileCompletionInfo> = appRepository.getProfileCompletion()

    fun deleteAvatar(onResult: (Result<User>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.deleteAvatar())
        }
    }

    fun deleteCover(onResult: (Result<User>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.deleteCover())
        }
    }

    fun followUser(userId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.followUser(userId))
        }
    }

    fun unfollowUser(userId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.unfollowUser(userId))
        }
    }

    fun cancelFollowRequest(userId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.cancelFollowRequest(userId))
        }
    }

    fun blockUser(userId: String, reason: String? = null, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(appRepository.blockUser(userId, reason))
        }
    }

    fun refreshNearby(latitude: Double, longitude: Double, radiusKm: Double = 20.0) {
        viewModelScope.launch {
            appRepository.refreshNearby(latitude, longitude, radiusKm)
        }
    }

    fun refreshProfileFeatures() {
        viewModelScope.launch {
            loadInvitations()
            loadVenueOwnerDashboard()
            refreshGamification()
        }
    }

    fun refreshGamification() {
        viewModelScope.launch {
            _gamificationLoading.value = true
            appRepository.getMyGamificationSummary().fold(
                onSuccess = { _gamificationSummary.value = it },
                onFailure = { android.util.Log.w("Profile", "Gamification summary failed", it) }
            )
            appRepository.getMyBadges().fold(
                onSuccess = { _badges.value = it },
                onFailure = { android.util.Log.w("Profile", "Badges load failed", it) }
            )
            _gamificationLoading.value = false
        }
    }

    fun markBadgeSeen(badgeId: String) {
        viewModelScope.launch {
            appRepository.markBadgeSeen(badgeId).onSuccess {
                _badges.update { badges -> badges.map { if (it.id == badgeId) it.copy(isSeen = true) else it } }
                _gamificationSummary.update { summary ->
                    summary?.copy(unseenBadgeCount = (summary.unseenBadgeCount - 1).coerceAtLeast(0))
                }
            }
        }
    }

    fun loadInvitations() {
        viewModelScope.launch {
            getMyInvitationsUseCase().fold(
                onSuccess = { _eventInvitations.value = it },
                onFailure = { android.util.Log.w("Profile", "Invitations load failed", it) }
            )
        }
    }

    fun loadClubPremiumSummary(clubId: String, onResult: (Result<com.example.domain.model.ClubPremiumSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.getClubPremiumSummary(clubId))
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

    fun cancelInvitation(invitationId: String) {
        viewModelScope.launch {
            cancelInvitationUseCase(invitationId).fold(
                onSuccess = { cancelled ->
                    _eventInvitations.update { list -> list.map { if (it.id == cancelled.id) cancelled else it } }
                    _profileFeedback.value = "Davet iptal edildi."
                },
                onFailure = { _profileFeedback.value = it.message ?: "Davet iptal edilemedi." }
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
            appRepository.refreshNotificationSummary()
        }
    }

    fun deletePostComment(postId: String, commentId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch { onResult(appRepository.deletePostComment(postId, commentId)) }
    }

    private fun loadVenueOwnerDashboard() {
        val role = currentUser.value?.role ?: return
        viewModelScope.launch {
            getVenueOwnerDashboardUseCase().fold(
                onSuccess = {
                    _venueOwnerDashboard.value = it
                    if (role == "VenueOwner" || role == "Admin") {
                        loadVenueOwnerOperations()
                    } else {
                        _venueOwnerReservations.value = emptyList()
                        _venueOwnerCalendar.value = emptyList()
                        _venueOwnerSlots.value = emptyList()
                    }
                },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan sahibi paneli alınamadı." }
            )
        }
    }

    fun loadVenueOwnerOperations(
        venueId: String? = null,
        status: String? = null,
        date: String? = null,
        onlyUpcoming: Boolean? = null
    ) {
        val now = java.time.LocalDate.now()
        viewModelScope.launch {
            getVenueOwnerReservationsUseCase(venueId, status, date, onlyUpcoming).fold(
                onSuccess = { _venueOwnerReservations.value = it },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan rezervasyonları alınamadı." }
            )
            getVenueOwnerCalendarUseCase(now.year, now.monthValue).fold(
                onSuccess = { _venueOwnerCalendar.value = it },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan takvimi alınamadı." }
            )
            val resolvedVenueId = venueId ?: _venueOwnerDashboard.value?.venues?.firstOrNull()?.id
            if (resolvedVenueId != null) {
                _selectedOwnerVenueId.value = resolvedVenueId
                getVenueOwnerSlotsUseCase(resolvedVenueId, date).fold(
                    onSuccess = { _venueOwnerSlots.value = it },
                    onFailure = { _profileFeedback.value = it.message ?: "Mekan slotları alınamadı." }
                )
            }
        }
    }

    fun selectOwnerVenue(venueId: String, date: String? = null) {
        _selectedOwnerVenueId.value = venueId
        viewModelScope.launch {
            getVenueOwnerSlotsUseCase(venueId, date).fold(
                onSuccess = { _venueOwnerSlots.value = it },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan slotları alınamadı." }
            )
        }
    }

    fun createOwnerVenue(venue: Venue, proofBytes: ByteArray?, proofFileName: String?, proofDocumentType: String? = null, proofExpiresAt: String? = null) {
        viewModelScope.launch {
            createVenueUseCase(venue, proofBytes, proofFileName, proofDocumentType, proofExpiresAt).fold(
                onSuccess = {
                    _profileFeedback.value = if (it.hasOwnershipProof) {
                        "Mekan olusturuldu ve onaya gonderildi."
                    } else {
                        "Mekan taslak olusturuldu. Yayina almak icin sahiplik kaniti yukleyin."
                    }
                    loadVenueOwnerDashboard()
                },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan olusturulamadi." }
            )
        }
    }

    fun uploadOwnerVenueProof(venueId: String, proofBytes: ByteArray, proofFileName: String, documentType: String? = null, expiresAt: String? = null) {
        viewModelScope.launch {
            uploadVenueOwnershipProofUseCase(venueId, proofBytes, proofFileName, documentType, expiresAt).fold(
                onSuccess = {
                    _profileFeedback.value = "Kanıt yüklendi ve saha tekrar onaya gönderildi."
                    loadVenueOwnerDashboard()
                },
                onFailure = { _profileFeedback.value = it.message ?: "Kanıt yüklenemedi." }
            )
        }
    }

    fun loadAdminVenueReviews(status: String? = "PendingReview") {
        viewModelScope.launch {
            getAdminVenuesUseCase(status).fold(
                onSuccess = { _adminVenueReviews.value = it },
                onFailure = { _profileFeedback.value = it.message ?: "Admin mekan listesi alinamadi." }
            )
        }
    }

    fun downloadVenueOwnershipProof(venueId: String, onResult: (Result<ByteArray>) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.downloadVenueOwnershipProof(venueId))
        }
    }

    fun approveVenueReview(venueId: String, status: String? = "PendingReview") {
        viewModelScope.launch {
            approveAdminVenueUseCase(venueId).fold(
                onSuccess = {
                    _profileFeedback.value = "Mekan onaylandi."
                    loadAdminVenueReviews(status)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan onaylanamadi." }
            )
        }
    }

    fun rejectVenueReview(venueId: String, reason: String, status: String? = "PendingReview") {
        viewModelScope.launch {
            rejectAdminVenueUseCase(venueId, reason).fold(
                onSuccess = {
                    _profileFeedback.value = "Mekan reddedildi."
                    loadAdminVenueReviews(status)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Mekan reddedilemedi." }
            )
        }
    }

    fun createOwnerSlot(venueId: String, startTimeIso: String, endTimeIso: String, price: Double, date: String? = null) {
        viewModelScope.launch {
            createVenueOwnerSlotUseCase(venueId, startTimeIso, endTimeIso, price).fold(
                onSuccess = {
                    _venueOwnerSlots.value = it
                    _profileFeedback.value = "Yeni slot oluşturuldu."
                    loadVenueOwnerOperations(venueId = venueId, date = date)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Slot oluşturulamadı." }
            )
        }
    }

    fun createOwnerSlotSchedule(venueId: String, date: String, opensAt: String, closesAt: String, price: Double) {
        viewModelScope.launch {
            appRepository.createVenueOwnerSlotSchedule(venueId, date, opensAt, closesAt, price, weekendMultiplier = 1.15, eveningMultiplier = 1.25, eveningStartsAt = "18:00:00").fold(
                onSuccess = {
                    _venueOwnerSlots.value = it
                    _profileFeedback.value = "Calisma saati slotlari olusturuldu."
                },
                onFailure = { _profileFeedback.value = it.message ?: "Calisma saati slotlari olusturulamadi." }
            )
        }
    }

    fun copyOwnerSlotSchedule(venueId: String, sourceWeekStart: String, targetWeekStart: String) {
        viewModelScope.launch {
            appRepository.copyVenueOwnerSlotSchedule(venueId, sourceWeekStart, targetWeekStart).fold(
                onSuccess = {
                    _profileFeedback.value = "${it.size} slot hedef haftaya kopyalandi."
                    loadVenueOwnerOperations(venueId = venueId, date = targetWeekStart)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Haftalik slot takvimi kopyalanamadi." }
            )
        }
    }

    fun setOwnerSlotAvailability(slotId: String, isAvailable: Boolean, venueId: String, date: String? = null) {
        viewModelScope.launch {
            setVenueOwnerSlotAvailabilityUseCase(slotId, isAvailable).fold(
                onSuccess = {
                    _venueOwnerSlots.value = it
                    _profileFeedback.value = if (isAvailable) "Slot satışa açıldı." else "Slot geçici olarak kapatıldı."
                    loadVenueOwnerOperations(venueId = venueId, date = date)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Slot durumu güncellenemedi." }
            )
        }
    }

    fun cancelOwnerReservation(reservationId: String, reason: String?, venueId: String? = null, date: String? = null) {
        viewModelScope.launch {
            cancelVenueOwnerReservationUseCase(reservationId, reason).fold(
                onSuccess = {
                    _profileFeedback.value = if (it.paymentStatus == "Refunded") {
                        "Rezervasyon iptal edildi ve kapora iadesi işlendi."
                    } else {
                        "Rezervasyon iptal edildi."
                    }
                    loadVenueOwnerOperations(venueId = venueId, date = date)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Rezervasyon iptal edilemedi." }
            )
        }
    }

    fun collectOwnerRemainingPayment(reservationId: String, venueId: String? = null, date: String? = null) {
        viewModelScope.launch {
            collectVenueOwnerRemainingPaymentUseCase(reservationId).fold(
                onSuccess = {
                    _profileFeedback.value = "Kalan odeme tahsil edildi."
                    loadVenueOwnerOperations(venueId = venueId, date = date)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Kalan odeme tahsil edilemedi." }
            )
        }
    }

    fun completeOwnerReservation(reservationId: String, venueId: String? = null, date: String? = null) {
        viewModelScope.launch {
            completeVenueOwnerReservationUseCase(reservationId).fold(
                onSuccess = {
                    _profileFeedback.value = "Rezervasyon tamamlandi."
                    loadVenueOwnerOperations(venueId = venueId, date = date)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Rezervasyon tamamlanamadi." }
            )
        }
    }

    fun markOwnerReservationNoShow(reservationId: String, note: String?, venueId: String? = null, date: String? = null) {
        viewModelScope.launch {
            markVenueOwnerReservationNoShowUseCase(reservationId, note).fold(
                onSuccess = {
                    _profileFeedback.value = "No-show kaydi acildi."
                    loadVenueOwnerOperations(venueId = venueId, date = date)
                },
                onFailure = { _profileFeedback.value = it.message ?: "No-show kaydi acilamadi." }
            )
        }
    }

    fun manualRefundOwnerReservation(reservationId: String, amount: Double, reason: String?, venueId: String? = null, date: String? = null) {
        viewModelScope.launch {
            manualRefundVenueOwnerReservationUseCase(reservationId, amount, reason).fold(
                onSuccess = {
                    _profileFeedback.value = "Manuel iade kayda gecirildi."
                    loadVenueOwnerOperations(venueId = venueId, date = date)
                },
                onFailure = { _profileFeedback.value = it.message ?: "Manuel iade islenemedi." }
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
                        updateEventCoverUseCase = container.updateEventCoverUseCase,
                        joinEventUseCase = container.joinEventUseCase,
                        joinEventWaitlistUseCase = container.joinEventWaitlistUseCase,
                        leaveEventWaitlistUseCase = container.leaveEventWaitlistUseCase,
                        searchUsersUseCase = container.searchUsersUseCase,
                        getMyInvitationsUseCase = container.getMyInvitationsUseCase,
                        inviteToEventUseCase = container.inviteToEventUseCase,
                        inviteUsersToEventUseCase = container.inviteUsersToEventUseCase,
                        createEventShareLinkUseCase = container.createEventShareLinkUseCase,
                        acceptInvitationUseCase = container.acceptInvitationUseCase,
                        declineInvitationUseCase = container.declineInvitationUseCase,
                        cancelInvitationUseCase = container.cancelInvitationUseCase,
                        getTeamsUseCase = container.getTeamsUseCase,
                        getTeamByIdUseCase = container.getTeamByIdUseCase,
                        createTeamUseCase = container.createTeamUseCase,
                        joinTeamUseCase = container.joinTeamUseCase,
                        challengeTeamUseCase = container.challengeTeamUseCase,
                        getVenuesUseCase = container.getVenuesUseCase,
                        getVenueByIdUseCase = container.getVenueByIdUseCase,
                        getReservationsUseCase = container.getReservationsUseCase,
                        createReservationUseCase = container.createReservationUseCase,
                        createVenueUseCase = container.createVenueUseCase,
                        uploadVenueOwnershipProofUseCase = container.uploadVenueOwnershipProofUseCase,
                        getAdminVenuesUseCase = container.getAdminVenuesUseCase,
                        approveAdminVenueUseCase = container.approveAdminVenueUseCase,
                        rejectAdminVenueUseCase = container.rejectAdminVenueUseCase,
                        getVenueOwnerDashboardUseCase = container.getVenueOwnerDashboardUseCase,
                        getVenueOwnerReservationsUseCase = container.getVenueOwnerReservationsUseCase,
                        getVenueOwnerCalendarUseCase = container.getVenueOwnerCalendarUseCase,
                        getVenueOwnerSlotsUseCase = container.getVenueOwnerSlotsUseCase,
                        createVenueOwnerSlotUseCase = container.createVenueOwnerSlotUseCase,
                        setVenueOwnerSlotAvailabilityUseCase = container.setVenueOwnerSlotAvailabilityUseCase,
                        cancelVenueOwnerReservationUseCase = container.cancelVenueOwnerReservationUseCase,
                        collectVenueOwnerRemainingPaymentUseCase = container.collectVenueOwnerRemainingPaymentUseCase,
                        completeVenueOwnerReservationUseCase = container.completeVenueOwnerReservationUseCase,
                        markVenueOwnerReservationNoShowUseCase = container.markVenueOwnerReservationNoShowUseCase,
                        manualRefundVenueOwnerReservationUseCase = container.manualRefundVenueOwnerReservationUseCase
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

sealed class ReservationDetailUiState {
    data object Loading : ReservationDetailUiState()
    data class Success(val detail: ReservationDetail) : ReservationDetailUiState()
    data class Error(val message: String) : ReservationDetailUiState()
}
