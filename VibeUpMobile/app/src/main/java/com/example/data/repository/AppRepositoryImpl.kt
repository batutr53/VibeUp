package com.example.data.repository

import com.example.data.api.ApiCallHandler
import com.example.data.api.ApiResponse
import com.example.data.api.AiEventAssistantRequestDto
import com.example.data.api.BlockUserRequestDto
import com.example.data.api.CategoryResponseDto
import com.example.data.api.CreateClubJoinRequestDto
import com.example.data.api.CreateClubRequestDto
import com.example.data.api.CreateComplaintRequestDto
import com.example.data.api.CreateEventInvitesRequestDto
import com.example.data.api.CreateEventShareLinkRequestDto
import com.example.data.api.CreatePostCommentRequestDto
import com.example.data.api.CreatePostRequestDto
import com.example.data.api.CreateStoryRequestDto
import com.example.data.api.EventParticipantResponseDto
import com.example.data.api.toDomain
import com.example.data.api.CreateReviewRequestDto
import com.example.data.api.CreateTeamJoinRequestDto
import com.example.data.api.LoginRequestDto
import com.example.data.api.MockSubscribeRequestDto
import com.example.data.api.OnboardingCompleteRequestDto
import com.example.data.api.RefreshTokenRequestDto
import com.example.data.api.ReactStoryRequestDto
import com.example.data.api.RegisterDeviceTokenRequestDto
import com.example.data.api.RegisterRequestDto
import com.example.data.api.RejectVenueRequestDto
import com.example.data.api.RemoveDeviceTokenRequestDto
import com.example.data.api.ReplyStoryRequestDto
import com.example.data.api.ResendCodeRequestDto
import com.example.data.api.UpdateBasicProfileRequestDto
import com.example.data.api.UpdateInterestsRequestDto
import com.example.data.api.UpdatePreferencesRequestDto
import com.example.data.api.UpdateNotificationTypeMuteRequestDto
import com.example.data.api.VerifyCodeRequestDto
import com.example.data.api.VibeUpApiService
import com.example.data.api.toCreateRequest
import com.example.data.api.toCreateVenueRequestDto
import com.example.data.api.toDomain
import com.example.data.api.toDto
import com.example.data.api.toNormalizedKey
import com.example.data.api.toUpdateProfileRequest
import com.example.data.mapper.toDomain as toChatRoomDetailDomain
import com.example.data.mapper.toDomain as toReviewDomain
import com.example.data.preference.SessionManager
import com.example.domain.model.CompletionSummary
import com.example.domain.model.CreateFootActivityDetail
import com.example.domain.model.CreateMotorRideDetail
import com.example.domain.model.EventOrganizerPremiumCapabilities
import com.example.domain.model.FootActivityDetail
import com.example.domain.model.FootActivityLiveStatus
import com.example.domain.model.FootActivityParticipantProfile
import com.example.domain.model.JoinFootActivityRequest
import com.example.domain.model.JoinMotorRideRequest
import com.example.domain.model.LiveStatus
import com.example.domain.model.MotorRideDetail
import com.example.domain.model.MotorRideParticipantProfile
import com.example.domain.model.PremiumSummary
import com.example.domain.model.RouteEventAccess
import com.example.domain.model.PaywallInfo
import com.example.domain.model.EventInvitation
import com.example.domain.model.EventShareLink
import com.example.domain.model.Badge
import com.example.domain.model.Club
import com.example.domain.model.Event
import com.example.domain.model.EventAdvancedStats
import com.example.domain.model.EventCategory
import com.example.domain.model.GamificationSummary
import com.example.domain.model.ProfileCompletionInfo
import com.example.domain.model.ProfileDetail
import com.example.domain.model.ProfileEventsSection
import com.example.domain.model.Reservation
import com.example.domain.model.Review
import com.example.domain.model.SocialMediaUpload
import com.example.domain.model.SocialPost
import com.example.domain.model.Story
import com.example.domain.model.StoryFeedGroup
import com.example.domain.model.StoryViewerItem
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
    private suspend fun <T> apiResult(message: String, block: suspend () -> T): Result<T> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try { Result.success(block()) } catch (e: Exception) { Result.failure(Exception(ApiCallHandler.parseException(e).ifBlank { message })) }
    }

    private val scope = CoroutineScope(Dispatchers.IO)
    private var cachedCategories: List<CategoryResponseDto> = emptyList()
    private var nearbyLatitude: Double? = null
    private var nearbyLongitude: Double? = null
    private var nearbyRadiusKm: Double = 20.0
    private var socialFeedPage = 1
    private val socialFeedPageSize = 10
    override var lastPaywall: PaywallInfo? = null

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

    private val _categoriesState = MutableStateFlow<List<EventCategory>>(emptyList())
    override val categoriesState: StateFlow<List<EventCategory>> = _categoriesState.asStateFlow()

    private val _teamsState = MutableStateFlow<List<Team>>(emptyList())
    override val teamsState: StateFlow<List<Team>> = _teamsState.asStateFlow()

    private val _venuesState = MutableStateFlow<List<Venue>>(emptyList())
    override val venuesState: StateFlow<List<Venue>> = _venuesState.asStateFlow()

    private val _reservationsState = MutableStateFlow<List<Reservation>>(emptyList())
    override val reservationsState: StateFlow<List<Reservation>> = _reservationsState.asStateFlow()

    private val _socialFeedState = MutableStateFlow<List<SocialPost>>(emptyList())
    override val socialFeedState: StateFlow<List<SocialPost>> = _socialFeedState.asStateFlow()

    private val _socialFeedLoadingState = MutableStateFlow(false)
    override val socialFeedLoadingState: StateFlow<Boolean> = _socialFeedLoadingState.asStateFlow()

    private val _socialFeedHasNextPageState = MutableStateFlow(true)
    override val socialFeedHasNextPageState: StateFlow<Boolean> = _socialFeedHasNextPageState.asStateFlow()

    private val _storiesState = MutableStateFlow<List<Story>>(emptyList())
    override val storiesState: StateFlow<List<Story>> = _storiesState.asStateFlow()
    private val _storyFeedGroupsState = MutableStateFlow<List<StoryFeedGroup>>(emptyList())
    override val storyFeedGroupsState: StateFlow<List<StoryFeedGroup>> = _storyFeedGroupsState.asStateFlow()
    private val _activeStoryGroupState = MutableStateFlow<StoryFeedGroup?>(null)
    override val activeStoryGroupState: StateFlow<StoryFeedGroup?> = _activeStoryGroupState.asStateFlow()

    private val _clubsState = MutableStateFlow<List<com.example.domain.model.Club>>(emptyList())
    override val clubsState: StateFlow<List<com.example.domain.model.Club>> = _clubsState.asStateFlow()

    private val _notificationsState = MutableStateFlow<List<com.example.domain.model.AppNotification>>(emptyList())
    override val notificationsState: StateFlow<List<com.example.domain.model.AppNotification>> = _notificationsState.asStateFlow()
    private val _notificationSummaryState = MutableStateFlow(com.example.domain.model.NotificationSummary())
    override val notificationSummaryState: StateFlow<com.example.domain.model.NotificationSummary> = _notificationSummaryState.asStateFlow()
    private val _notificationPreferencesState = MutableStateFlow(com.example.domain.model.NotificationPreferences())
    override val notificationPreferencesState: StateFlow<com.example.domain.model.NotificationPreferences> = _notificationPreferencesState.asStateFlow()
    private val _hasMoreNotificationsState = MutableStateFlow(false)
    override val hasMoreNotificationsState: StateFlow<Boolean> = _hasMoreNotificationsState.asStateFlow()
    private var notificationsPage = 1
    private var notificationsCategory: String? = null
    private var notificationsUnreadOnly: Boolean? = null

    private suspend fun loadInitialData() {
        try {
            val categoriesRes = apiService?.getCategories()
            if (categoriesRes?.success == true && categoriesRes.data != null) {
                cachedCategories = categoriesRes.data
                _categoriesState.value = categoriesRes.data.map { it.toDomain() }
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

        refreshSocial()
        refreshClubs()
        refreshNotifications()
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

    override suspend fun hasActiveSession(): Boolean {
        return sessionManager?.hasActiveSession() == true
    }

    override suspend fun getRememberMeSettings(): Pair<Boolean, String?> {
        val settings = sessionManager?.getRememberMeSettings() ?: return true to null
        return settings.rememberMe to settings.loginId
    }

    override suspend fun login(
        emailOrPhone: String,
        password: String,
        rememberMe: Boolean
    ): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val loginId = if (emailOrPhone.contains('@')) {
                emailOrPhone.trim()
            } else {
                com.example.domain.validation.PhoneValidator.normalize(emailOrPhone)
            }
            val response = apiService.login(LoginRequestDto(loginId, password))
            if (response.success && response.data != null) {
                val data = response.data
                val domainUser = data.user.toDomain()
                sessionManager?.saveSession(domainUser, data.accessToken, data.refreshToken)
                sessionManager?.saveRememberMeSettings(rememberMe, loginId)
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

    override suspend fun register(firstName: String, lastName: String, email: String, phone: String, password: String, confirmPassword: String, acceptTerms: Boolean): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val fullName = "$firstName $lastName".trim()
            val response = apiService.register(
                RegisterRequestDto(
                    fullName = fullName,
                    firstName = firstName,
                    lastName = lastName,
                    email = email,
                    phone = phone,
                    password = password,
                    confirmPassword = confirmPassword,
                    acceptTerms = acceptTerms,
                    acceptKvkk = acceptTerms
                )
            )
            if (response.success && response.data != null) {
                val data = response.data
                val domainUser = data.user.toDomain()
                sessionManager?.saveSession(domainUser, data.accessToken, data.refreshToken)
                _currentUserState.value = domainUser
                Result.success(domainUser)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kayıt başarısız.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun verifyCode(emailOrPhone: String, code: String): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.verifyCode(
                VerifyCodeRequestDto(
                    emailOrPhone = emailOrPhone.trim().lowercase(),
                    code = code.filter { it.isDigit() }.trim()
                )
            )
            if (response.success && response.data != null) {
                val data = response.data
                val domainUser = data.user.toDomain()
                sessionManager?.saveSession(domainUser, data.accessToken, data.refreshToken)
                _currentUserState.value = domainUser
                Result.success(domainUser)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kod doğrulanamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun resendCode(emailOrPhone: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.resendCode(ResendCodeRequestDto(emailOrPhone.trim().lowercase()))
            if (response.success) Result.success(Unit) else Result.failure(Exception(getApiErrorMessage(response, "Kod tekrar gönderilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun checkUsername(username: String): Result<Boolean> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.checkUsername(username)
            if (response.success && response.data != null) Result.success(response.data.isAvailable)
            else Result.failure(Exception(getApiErrorMessage(response, "Kullanıcı adı kontrol edilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updateBasicProfile(username: String, birthDate: String, city: String, district: String?, avatarUrl: String?, bio: String?): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.updateBasicProfile(UpdateBasicProfileRequestDto(username, birthDate, city, district, avatarUrl, bio))
            if (response.success && response.data != null) {
                val updated = response.data.toDomain()
                sessionManager?.saveSession(updated, sessionManager?.getAccessToken().orEmpty(), sessionManager?.getRefreshToken().orEmpty())
                _currentUserState.value = updated
                Result.success(updated)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updateOnboardingInterests(interests: List<String>, activityPreferences: List<String>): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.updateInterests(UpdateInterestsRequestDto(interests, activityPreferences))
            if (response.success && response.data != null) {
                val updated = response.data.toDomain()
                _currentUserState.value = updated
                Result.success(updated)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "İlgi alanları kaydedilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updateOnboardingPreferences(purposes: List<String>): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.updatePreferences(UpdatePreferencesRequestDto(purposes))
            if (response.success && response.data != null) {
                val updated = response.data.toDomain()
                _currentUserState.value = updated
                Result.success(updated)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Tercihler kaydedilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun completeOnboarding(completed: Boolean): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.completeOnboarding(OnboardingCompleteRequestDto(completed))
            if (response.success && response.data != null) {
                val updated = response.data.user.toDomain()
                sessionManager?.saveSession(updated, sessionManager?.getAccessToken().orEmpty(), sessionManager?.getRefreshToken().orEmpty())
                _currentUserState.value = updated
                scope.launch { loadInitialData() }
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Onboarding tamamlanamadı.")))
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

    override suspend fun updateCover(byteArray: ByteArray, fileName: String): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val requestFile = byteArray.toRequestBody("image/*".toMediaType())
            val body = MultipartBody.Part.createFormData("file", fileName, requestFile)
            val response = apiService.uploadCover(body)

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
                Result.failure(Exception(getApiErrorMessage(response, "Kapak fotoğrafı güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updatePrivacy(user: User): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.updatePrivacy(
                com.example.data.api.UpdatePrivacySettingsRequestDto(
                    profileVisibility = user.profileVisibility,
                    joinedEventsVisibility = user.joinedEventsVisibility,
                    createdEventsVisibility = user.createdEventsVisibility,
                    showPastEvents = user.showPastEvents,
                    showActiveEvents = user.showActiveEvents,
                    messagePermission = user.messagePermission,
                    defaultPostVisibility = user.defaultPostVisibility,
                    defaultStoryVisibility = user.defaultStoryVisibility,
                    showMutualEvents = user.showMutualEvents,
                    showOnlineStatus = user.showOnlineStatus,
                    showReadReceipts = user.showReadReceipts
                )
            )
            if (response.success && response.data != null) {
                val updated = response.data.toDomain()
                sessionManager?.saveSession(
                    updated,
                    sessionManager?.getAccessToken().orEmpty(),
                    sessionManager?.getRefreshToken().orEmpty()
                )
                _currentUserState.value = updated
                Result.success(updated)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Gizlilik ayarları güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun refreshSocial(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            socialFeedPage = 1
            _socialFeedLoadingState.value = true
            val feedResponse = apiService.getSocialFeed(page = socialFeedPage, pageSize = socialFeedPageSize)
            if (feedResponse.success && feedResponse.data != null) {
                _socialFeedState.value = feedResponse.data.items.map { it.toDomain() }
                _socialFeedHasNextPageState.value = feedResponse.data.hasNextPage
            } else {
                _socialFeedHasNextPageState.value = false
            }
            val storiesResponse = apiService.getStoryFeed()
            if (storiesResponse.success && storiesResponse.data != null) {
                val groups = storiesResponse.data.items.map { it.toDomain() }
                _storyFeedGroupsState.value = groups
                _storiesState.value = groups.flatMap { it.stories }
            } else {
                val legacyStories = apiService.getStories()
                if (legacyStories.success && legacyStories.data != null) {
                    _storiesState.value = legacyStories.data.map { it.toDomain() }
                }
            }
            _socialFeedLoadingState.value = false
            Result.success(Unit)
        } catch (e: Exception) {
            _socialFeedLoadingState.value = false
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun loadMoreSocialFeed(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        if (_socialFeedLoadingState.value || !_socialFeedHasNextPageState.value) {
            return Result.success(Unit)
        }

        return try {
            _socialFeedLoadingState.value = true
            val nextPage = socialFeedPage + 1
            val response = apiService.getSocialFeed(page = nextPage, pageSize = socialFeedPageSize)
            if (response.success && response.data != null) {
                val newItems = response.data.items.map { it.toDomain() }
                _socialFeedState.update { current ->
                    (current + newItems).distinctBy { it.id }
                }
                socialFeedPage = response.data.page
                _socialFeedHasNextPageState.value = response.data.hasNextPage
                _socialFeedLoadingState.value = false
                Result.success(Unit)
            } else {
                _socialFeedLoadingState.value = false
                Result.failure(Exception(getApiErrorMessage(response, "Akışın devamı yüklenemedi.")))
            }
        } catch (e: Exception) {
            _socialFeedLoadingState.value = false
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getSocialFeed(scope: String, page: Int, pageSize: Int, sort: String, category: String?, city: String?): Result<List<SocialPost>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getSocialFeed(page = page, pageSize = pageSize, scope = scope, sort = sort, category = category, city = city)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Akış getirilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun uploadSocialMedia(byteArray: ByteArray, fileName: String, contentType: String): Result<SocialMediaUpload> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val requestFile = byteArray.toRequestBody(contentType.toMediaType())
            val body = MultipartBody.Part.createFormData("file", fileName, requestFile)
            val response = apiService.uploadSocialMedia(body)
            if (response.success && response.data != null) {
                Result.success(
                    SocialMediaUpload(
                        url = response.data.url,
                        type = response.data.type,
                        thumbnailUrl = response.data.thumbnailUrl,
                        contentType = response.data.contentType
                    )
                )
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Medya yüklenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun createPost(text: String, visibility: String, media: List<SocialMediaUpload>): Result<SocialPost> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.createPost(
                CreatePostRequestDto(
                    text = text,
                    visibility = visibility,
                    media = media.map { com.example.data.api.CreatePostMediaRequestDto(type = it.type, url = it.url, thumbnailUrl = it.thumbnailUrl) }
                )
            )
            if (response.success && response.data != null) {
                val post = response.data.toDomain()
                _socialFeedState.update { listOf(post) + it }
                Result.success(post)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Gönderi oluşturulamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getUserPosts(userId: String, page: Int, pageSize: Int): Result<List<SocialPost>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getUserPosts(userId = userId, page = page, pageSize = pageSize)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil gönderileri alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getPostById(postId: String): Result<SocialPost> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getPostById(postId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Gönderi alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getPostComments(postId: String): Result<List<com.example.domain.model.PostComment>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getPostComments(postId)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Yorumlar alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getPostLikes(postId: String): Result<List<com.example.domain.model.PostLikeUser>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getPostLikes(postId)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Beğeniler alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun commentPost(postId: String, text: String, parentCommentId: String?): Result<com.example.domain.model.PostComment> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.commentPost(postId, CreatePostCommentRequestDto(text = text, parentCommentId = parentCommentId))
            if (response.success && response.data != null) {
                val comment = response.data.toDomain()
                _socialFeedState.update { current ->
                    current.map {
                        if (it.id == postId) it.copy(commentCount = it.commentCount + 1) else it
                    }
                }
                Result.success(comment)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Yorum gönderilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun createStory(text: String, visibility: String, media: SocialMediaUpload?): Result<Story> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val normalizedVisibility = when (visibility) {
                "Public" -> "Everyone"
                "Private" -> "OnlyMe"
                else -> visibility
            }
            val mediaType = when {
                media?.type.equals("Video", ignoreCase = true) -> "Video"
                media != null -> "Image"
                else -> "Text"
            }
            val response = apiService.createStoryV2(
                CreateStoryRequestDto(
                    type = mediaType,
                    text = text,
                    textContent = text,
                    mediaUrl = media?.url,
                    thumbnailUrl = media?.thumbnailUrl,
                    backgroundColor = if (mediaType == "Text") "#111827" else null,
                    textColor = if (mediaType == "Text") "#FFFFFF" else null,
                    visibility = normalizedVisibility
                )
            )
            if (response.success && response.data != null) {
                val story = response.data.toDomain()
                refreshSocial()
                Result.success(story)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Hikaye oluşturulamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getStoryById(storyId: String): Result<Story> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getStoryByIdV2(storyId)
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else {
                val legacy = apiService.getStoryById(storyId)
                if (legacy.success && legacy.data != null) Result.success(legacy.data.toDomain())
                else Result.failure(Exception(getApiErrorMessage(response, "Hikaye alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun viewStory(storyId: String): Result<Story> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.viewStoryV2(storyId)
            if (response.success && response.data != null) {
                val story = response.data.toDomain()
                updateStoryInState(story)
                Result.success(story)
            } else {
                val legacy = apiService.viewStory(storyId)
                if (legacy.success && legacy.data != null) {
                    val story = legacy.data.toDomain()
                    updateStoryInState(story)
                    Result.success(story)
                } else Result.failure(Exception(getApiErrorMessage(response, "Hikaye görüntülenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun reactStory(storyId: String, type: String): Result<Story> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.reactStoryV2(storyId, ReactStoryRequestDto(type = type, reactionType = type))
            if (response.success && response.data != null) {
                val story = response.data.toDomain()
                updateStoryInState(story)
                Result.success(story)
            } else {
                val legacy = apiService.reactStory(storyId, ReactStoryRequestDto(type))
                if (legacy.success && legacy.data != null) {
                    val story = legacy.data.toDomain()
                    updateStoryInState(story)
                    Result.success(story)
                } else Result.failure(Exception(getApiErrorMessage(response, "Tepki gönderilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun replyStory(storyId: String, text: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.replyStoryV2(storyId, ReplyStoryRequestDto(text))
            if (response.success) {
                Result.success(Unit)
            } else {
                runSocialUnitCall("Hikaye cevabı gönderilemedi.") {
                    apiService.replyStory(storyId, ReplyStoryRequestDto(text))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun deleteStory(storyId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.deleteStory(storyId)
            if (response.success) {
                refreshSocial()
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Hikaye silinemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getStoryViewers(storyId: String): Result<List<StoryViewerItem>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getStoryViewers(storyId)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Görüntüleyenler alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getUserStories(userId: String): Result<List<Story>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getUserStories(userId)
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kullanıcı hikayeleri alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override fun setActiveStoryGroup(group: StoryFeedGroup?) {
        _activeStoryGroupState.value = group
    }

    private fun updateStoryInState(story: Story) {
        _storiesState.update { current -> current.map { if (it.id == story.id) story else it } }
        _storyFeedGroupsState.update { groups ->
            groups.map { group ->
                val updatedStories = group.stories.map { if (it.id == story.id) story else it }
                group.copy(
                    stories = updatedStories,
                    hasUnviewedStory = updatedStories.any { !it.isViewedByCurrentUser }
                )
            }
        }
    }

    override suspend fun getFollowRequests(): Result<List<com.example.domain.model.FollowRequest>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getFollowRequests()
            if (response.success && response.data != null) Result.success(response.data.map { it.toDomain() })
            else Result.failure(Exception(getApiErrorMessage(response, "Takip istekleri alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun acceptFollowRequest(requestId: String): Result<Unit> = runSocialUnitCall("Takip isteği kabul edilemedi.") {
        apiService?.acceptFollowRequest(requestId)
    }

    override suspend fun rejectFollowRequest(requestId: String): Result<Unit> = runSocialUnitCall("Takip isteği reddedilemedi.") {
        apiService?.rejectFollowRequest(requestId)
    }

    override suspend fun getBlockedUsers(): Result<List<User>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getBlockedUsers()
            if (response.success && response.data != null) Result.success(response.data.map { it.toDomain() })
            else Result.failure(Exception(getApiErrorMessage(response, "Engellenen kullanıcılar alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun refreshClubs(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getClubs()
            if (response.success && response.data != null) {
                _clubsState.value = response.data.items.map { it.toDomain() }
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kulüpler alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getClubById(clubId: String): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getClubById(clubId)
            if (response.success && response.data != null) {
                lastPaywall = null
                val club = response.data.toDomain()
                _clubsState.update { current ->
                    listOf(club) + current.filterNot { it.id == club.id }
                }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kulüp detayı alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun createClub(name: String, description: String, visibility: String): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.createClub(CreateClubRequestDto(name = name, description = description, visibility = visibility))
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { listOf(club) + it.filterNot { existing -> existing.id == club.id } }
                Result.success(club)
            } else {
                lastPaywall = response.paywall?.toDomain()
                Result.failure(Exception(getApiErrorMessage(response, "Kulüp oluşturulamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun followClub(clubId: String, followed: Boolean): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = if (followed) apiService.followClub(clubId) else apiService.unfollowClub(clubId)
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { current -> current.map { if (it.id == club.id) club else it } }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kulüp takibi güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun requestClubMembership(clubId: String, message: String?): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.requestClubMembership(clubId, CreateClubJoinRequestDto(message?.takeIf { it.isNotBlank() }))
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { current -> current.map { if (it.id == club.id) club else it } }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Üyelik isteği gönderilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getClubJoinRequests(clubId: String): Result<List<com.example.domain.model.ClubJoinRequest>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getClubJoinRequests(clubId)
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Üyelik istekleri alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun approveClubJoinRequest(clubId: String, requestId: String): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.approveClubJoinRequest(clubId, requestId)
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { current -> listOf(club) + current.filterNot { it.id == club.id } }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Üyelik isteği onaylanamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun rejectClubJoinRequest(clubId: String, requestId: String): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.rejectClubJoinRequest(clubId, requestId)
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { current -> listOf(club) + current.filterNot { it.id == club.id } }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Üyelik isteği reddedilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun setClubFavorite(clubId: String, favorite: Boolean): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.setClubFavorite(clubId, favorite)
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { current -> current.map { if (it.id == club.id) club else it } }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kulup favorisi guncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getFavorites(): Result<com.example.domain.model.Favorites> = apiResult("Favoriler alinamadi.") {
        val data = apiService!!.getFavorites().data!!
        com.example.domain.model.Favorites(data.clubs.map { it.toDomain() }, data.venues.map { it.toDomain() })
    }
    override suspend fun getTrustScore(): Result<com.example.domain.model.TrustScoreSummary> = apiResult("Guven puani alinamadi.") {
        apiService!!.getTrustScore().data!!.toDomain()
    }
    override suspend fun createTrustScoreAppeal(reason: String): Result<com.example.domain.model.TrustScoreAppeal> = apiResult("Itiraz olusturulamadi.") {
        apiService!!.createTrustScoreAppeal(com.example.data.api.CreateTrustScoreAppealRequestDto(reason)).data!!.toDomain()
    }
    override suspend fun getClubCalendar(clubId: String, year: Int, month: Int): Result<List<com.example.domain.model.ClubCalendarEvent>> = apiResult("Takvim alinamadi.") {
        apiService!!.getClubCalendar(clubId, year, month).data!!.map { it.toDomain() }
    }
    override suspend fun updateClubEventSeries(clubId: String, recurrenceGroupId: String, title: String): Result<List<com.example.domain.model.ClubCalendarEvent>> = apiResult("Seri guncellenemedi.") {
        apiService!!.updateClubEventSeries(clubId, recurrenceGroupId, com.example.data.api.UpdateClubEventSeriesRequestDto(title)).data!!.map { it.toDomain() }
    }
    override suspend fun cancelClubEventSeries(clubId: String, recurrenceGroupId: String): Result<Unit> = apiResult("Seri iptal edilemedi.") {
        apiService!!.cancelClubEventSeries(clubId, recurrenceGroupId); Unit
    }

    override suspend fun updateClubMemberRole(clubId: String, userId: String, role: String, canManageMembers: Boolean?, canManageEvents: Boolean?, canSendAnnouncements: Boolean?, canViewAnalytics: Boolean?): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.updateClubMemberRole(clubId, userId, com.example.data.api.UpdateClubMemberRoleRequestDto(role, canManageMembers, canManageEvents, canSendAnnouncements, canViewAnalytics))
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { current -> listOf(club) + current.filterNot { it.id == club.id } }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Uye rolu guncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun sendClubEventReminder(clubId: String, eventId: String, message: String?): Result<Int> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.sendClubEventReminder(clubId, eventId, com.example.data.api.SendClubEventReminderRequestDto(message?.takeIf { it.isNotBlank() }))
            if (response.success && response.data != null) {
                Result.success(response.data.notifiedParticipantCount)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Etkinlik hatirlatmasi gonderilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getConnectionSuggestions(): Result<List<com.example.domain.model.ConnectionSuggestion>> = apiResult("Baglanti onerileri alinamadi.") {
        apiService!!.getConnectionSuggestions().data!!.map { it.toDomain() }
    }

    override suspend fun getPostEventConnections(): Result<List<com.example.domain.model.ConnectionSuggestion>> = apiResult("Etkinlik sonrasi baglantilar alinamadi.") {
        apiService!!.getPostEventConnections().data!!.map { it.toDomain() }
    }

    override suspend fun createClubPoll(clubId: String, question: String, options: List<String>): Result<com.example.domain.model.ClubPoll> = apiResult("Anket olusturulamadi.") {
        apiService!!.createClubPoll(clubId, com.example.data.api.CreateClubPollRequestDto(question, options)).data!!.toDomain()
    }

    override suspend fun voteClubPoll(clubId: String, pollId: String, optionId: String): Result<com.example.domain.model.ClubPoll> = apiResult("Anket oyu kaydedilemedi.") {
        apiService!!.voteClubPoll(clubId, pollId, com.example.data.api.VoteClubPollRequestDto(optionId)).data!!.toDomain()
    }

    override suspend fun addClubAlbumItem(clubId: String, media: com.example.domain.model.SocialMediaUpload, caption: String): Result<com.example.domain.model.ClubAlbumItem> = apiResult("Album gorseli eklenemedi.") {
        apiService!!.addClubAlbumItem(clubId, com.example.data.api.CreateClubAlbumItemRequestDto(media.url, media.thumbnailUrl, caption)).data!!.toDomain()
    }

    override suspend fun removeClubMember(clubId: String, userId: String): Result<com.example.domain.model.Club> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.removeClubMember(clubId, userId)
            if (response.success && response.data != null) {
                val club = response.data.toDomain()
                _clubsState.update { current -> listOf(club) + current.filterNot { it.id == club.id } }
                Result.success(club)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Uye kulup listesinden cikarilamadi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun refreshNotifications(category: String?, unreadOnly: Boolean?): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getMyNotifications(page = 1, category = category, unreadOnly = unreadOnly)
            if (response.success && response.data != null) {
                _notificationsState.value = response.data.items.map { it.toDomain() }
                notificationsPage = 1
                notificationsCategory = category
                notificationsUnreadOnly = unreadOnly
                _hasMoreNotificationsState.value = response.data.hasNextPage
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Bildirimler alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getFollowers(userId: String): Result<List<com.example.domain.model.SocialConnection>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.getFollowers(userId)
            if (response.success && response.data != null) Result.success(response.data.items.map { it.toDomain() })
            else Result.failure(Exception(getApiErrorMessage(response, "Takipciler alinamadi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getFollowing(userId: String): Result<List<com.example.domain.model.SocialConnection>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.getFollowing(userId)
            if (response.success && response.data != null) Result.success(response.data.items.map { it.toDomain() })
            else Result.failure(Exception(getApiErrorMessage(response, "Takip edilenler alinamadi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun deletePostComment(postId: String, commentId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.deletePostComment(postId, commentId)
            if (response.success) {
                _socialFeedState.update { current ->
                    current.map { if (it.id == postId) it.copy(commentCount = (it.commentCount - 1).coerceAtLeast(0)) else it }
                }
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Yorum silinemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updatePost(postId: String, text: String, visibility: String): Result<SocialPost> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.updatePost(postId, com.example.data.api.UpdatePostRequestDto(text, visibility))
            if (response.success && response.data != null) {
                val post = response.data.toDomain()
                _socialFeedState.update { current -> current.map { if (it.id == postId) post else it } }
                Result.success(post)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Gönderi güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun deletePost(postId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.deletePost(postId)
            if (response.success) {
                _socialFeedState.update { current -> current.filterNot { it.id == postId } }
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Gönderi silinemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun loadMoreNotifications(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        if (!_hasMoreNotificationsState.value) return Result.success(Unit)
        return try {
            val nextPage = notificationsPage + 1
            val response = apiService.getMyNotifications(page = nextPage, category = notificationsCategory, unreadOnly = notificationsUnreadOnly)
            if (response.success && response.data != null) {
                _notificationsState.update { current ->
                    (current + response.data.items.map { it.toDomain() }).distinctBy { it.id }
                }
                notificationsPage = nextPage
                _hasMoreNotificationsState.value = response.data.hasNextPage
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Daha fazla bildirim alinamadi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun refreshNotificationSummary(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getNotificationSummary()
            if (response.success && response.data != null) {
                _notificationSummaryState.value = response.data.toDomain()
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Bildirim özeti alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun markNotificationAsRead(notificationId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.markNotificationAsRead(notificationId)
            if (response.success) {
                _notificationsState.update { current -> current.map { if (it.id == notificationId) it.copy(isRead = true) else it } }
                refreshNotificationSummary()
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Bildirim güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun markAllNotificationsAsRead(category: String?): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.markAllNotificationsAsRead(category)
            if (response.success) {
                _notificationsState.update { current ->
                    current.map { if (category.isNullOrBlank() || category.equals("All", true) || it.category.equals(category, true)) it.copy(isRead = true) else it }
                }
                refreshNotificationSummary()
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Bildirimler güncellenemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun deleteNotification(notificationId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.deleteNotification(notificationId)
            if (response.success) {
                _notificationsState.update { current -> current.filterNot { it.id == notificationId } }
                refreshNotificationSummary()
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Bildirim silinemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun deleteAllNotifications(category: String?): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.deleteAllNotifications(category)
            if (response.success) {
                _notificationsState.update { current ->
                    current.filterNot { category.isNullOrBlank() || category.equals("All", true) || it.category.equals(category, true) }
                }
                refreshNotificationSummary()
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Bildirimler silinemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun refreshNotificationPreferences(): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getNotificationPreferences()
            if (response.success && response.data != null) {
                _notificationPreferencesState.value = response.data.toDomain()
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Bildirim tercihleri alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updateNotificationPreferences(preferences: com.example.domain.model.NotificationPreferences): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.updateNotificationPreferences(preferences.toDto())
            if (response.success && response.data != null) {
                _notificationPreferencesState.value = response.data.toDomain()
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Bildirim tercihleri güncellenemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun updateNotificationTypeMute(type: String, isMuted: Boolean): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.updateNotificationTypeMute(type, UpdateNotificationTypeMuteRequestDto(isMuted))
            if (response.success && response.data != null) {
                _notificationPreferencesState.value = response.data.toDomain()
                Result.success(Unit)
            } else Result.failure(Exception(getApiErrorMessage(response, "Bildirim tipi tercihi guncellenemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun createComplaint(targetType: String, targetId: String, reason: String, description: String): Result<com.example.domain.model.Complaint> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val normalized = targetType.lowercase()
            val request = CreateComplaintRequestDto(
                targetType = targetType,
                targetUserId = targetId.takeIf { normalized == "user" },
                eventId = targetId.takeIf { normalized == "event" },
                venueId = targetId.takeIf { normalized == "venue" },
                postId = targetId.takeIf { normalized == "post" },
                postCommentId = targetId.takeIf { normalized == "comment" || normalized == "postcomment" },
                clubId = targetId.takeIf { normalized == "club" },
                chatRoomId = targetId.takeIf { normalized == "chatroom" },
                chatMessageId = targetId.takeIf { normalized == "message" || normalized == "chatmessage" },
                reason = reason,
                description = description
            )
            val response = apiService.createComplaint(request)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Şikayet gönderilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun likePost(postId: String, liked: Boolean): Result<SocialPost> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = if (liked) apiService.likePost(postId) else apiService.unlikePost(postId)
            if (response.success && response.data != null) {
                val post = response.data.toDomain()
                _socialFeedState.update { current -> current.map { if (it.id == post.id) post else it } }
                Result.success(post)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Gönderi güncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun savePost(postId: String, saved: Boolean): Result<SocialPost> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = if (saved) apiService.savePost(postId) else apiService.unsavePost(postId)
            if (response.success && response.data != null) {
                val post = response.data.toDomain()
                _socialFeedState.update { current -> current.map { if (it.id == post.id) post else it } }
                Result.success(post)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kaydetme işlemi başarısız.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun followUser(userId: String): Result<Unit> = runSocialUnitCall("Takip işlemi yapılamadı.") {
        apiService?.followUser(userId)
    }

    override suspend fun unfollowUser(userId: String): Result<Unit> = runSocialUnitCall("Takip bırakılamadı.") {
        apiService?.unfollowUser(userId)
    }

    override suspend fun cancelFollowRequest(userId: String): Result<Unit> = runSocialUnitCall("Takip isteği iptal edilemedi.") {
        apiService?.cancelFollowRequest(userId)
    }

    override suspend fun blockUser(userId: String, reason: String?): Result<Unit> = runSocialUnitCall("Kullanıcı engellenemedi.") {
        apiService?.blockUser(userId, BlockUserRequestDto(reason))
    }

    override suspend fun unblockUser(userId: String): Result<Unit> = runSocialUnitCall("Engel kaldırılamadı.") {
        apiService?.unblockUser(userId)
    }

    override suspend fun getOrCreateDirectChat(userId: String): Result<com.example.domain.model.ChatRoomDetail> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getOrCreateDirectChat(userId)
            if (response.success && response.data != null) {
                Result.success(response.data.toChatRoomDetailDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Özel sohbet açılamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    private suspend fun <T> runSocialUnitCall(defaultError: String, call: suspend () -> ApiResponse<T>?): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = call()
            if (response?.success == true) Result.success(Unit)
            else Result.failure(Exception(response?.message ?: defaultError))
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

    override suspend fun createEvent(event: Event, motorRideDetail: CreateMotorRideDetail?, footActivityDetail: CreateFootActivityDetail?): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val categoryId = resolveCategoryId(event.category)
                ?: return Result.failure(Exception("Etkinlik kategorisi backend ile eşleşmedi: ${event.category}"))

            val motorDto = motorRideDetail?.toCreateRequest()
            val footDto = footActivityDetail?.toCreateRequest()
            val response = apiService.createEvent(event.toCreateRequest(categoryId, motorDto, footDto))
            if (response.success && response.data != null) {
                val createdEvent = response.data.toDomain()
                _eventsState.update { current -> listOf(createdEvent) + current }
                fetchProfileMe()
                Result.success(createdEvent)
            } else {
                lastPaywall = response.paywall?.toDomain()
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

    override suspend fun approveEventParticipant(eventId: String, participantId: String): Result<Event> =
        updateEventParticipantStatus(
            eventId = eventId,
            participantId = participantId,
            action = { apiService?.approveEventParticipant(eventId, participantId) },
            fallbackMessage = "Katılımcı onaylanamadı."
        )

    override suspend fun rejectEventParticipant(eventId: String, participantId: String): Result<Event> =
        updateEventParticipantStatus(
            eventId = eventId,
            participantId = participantId,
            action = { apiService?.rejectEventParticipant(eventId, participantId) },
            fallbackMessage = "Katılımcı reddedilemedi."
        )

    override suspend fun performEventQrCheckIn(eventId: String, participantUserId: String): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.performEventQrCheckIn(eventId, participantUserId)
            if (response.success) {
                val updatedEvent = getEventById(eventId)
                    ?: return Result.failure(Exception("Güncel etkinlik detayı alınamadı."))

                _eventsState.update { list ->
                    list.map { if (it.id == eventId) updatedEvent else it }
                }
                Result.success(updatedEvent)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Check-in tamamlanamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getEventAdvancedStats(eventId: String): Result<EventAdvancedStats> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getEventAdvancedStats(eventId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                lastPaywall = response.paywall?.toDomain()
                Result.failure(Exception(getApiErrorMessage(response, "Gelişmiş istatistikler alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun generateEventAiContent(eventId: String, prompt: String, mode: String): Result<String> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.generateEventAiContent(
                eventId,
                AiEventAssistantRequestDto(prompt = prompt, mode = mode)
            )
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                lastPaywall = response.paywall?.toDomain()
                Result.failure(Exception(getApiErrorMessage(response, "AI içerik üretilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    private suspend fun updateEventParticipantStatus(
        eventId: String,
        participantId: String,
        action: suspend () -> ApiResponse<EventParticipantResponseDto>?,
        fallbackMessage: String
    ): Result<Event> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = action()
            if (response?.success == true) {
                val updatedEvent = getEventById(eventId)
                    ?: return Result.failure(Exception("Güncel etkinlik detayı alınamadı."))

                _eventsState.update { list ->
                    list.map { if (it.id == eventId) updatedEvent else it }
                }
                Result.success(updatedEvent)
            } else {
                Result.failure(Exception(response?.let { getApiErrorMessage(it, fallbackMessage) } ?: fallbackMessage))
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

    override suspend fun getUserById(userId: String): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))

        return try {
            val response = apiService.getProfileById(userId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getMyProfileDetail(): Result<ProfileDetail> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getMyProfileDetail()
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil detayı alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getProfileDetail(userId: String): Result<ProfileDetail> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getProfileDetailById(userId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil detayı alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getProfileDetailByUsername(username: String): Result<ProfileDetail> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getProfileDetailByUsername(username)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil bulunamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getProfileEvents(userId: String): Result<ProfileEventsSection> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getProfileEvents(userId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil etkinlikleri alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getProfileClubs(userId: String, page: Int, pageSize: Int): Result<List<Club>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getProfileClubs(userId, page, pageSize)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil kulüpleri alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getProfileBadges(userId: String): Result<List<Badge>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getProfileBadges(userId)
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil rozetleri alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getProfileCompletion(): Result<ProfileCompletionInfo> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getProfileCompletion()
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil tamamlama durumu alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun deleteAvatar(): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.deleteAvatar()
            if (response.success && response.data != null) {
                val user = response.data.toDomain()
                sessionManager?.saveSession(
                    user,
                    sessionManager?.getAccessToken().orEmpty(),
                    sessionManager?.getRefreshToken().orEmpty()
                )
                _currentUserState.value = user
                Result.success(user)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Profil fotoğrafı kaldırılamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun deleteCover(): Result<User> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.deleteCover()
            if (response.success && response.data != null) {
                val user = response.data.toDomain()
                sessionManager?.saveSession(
                    user,
                    sessionManager?.getAccessToken().orEmpty(),
                    sessionManager?.getRefreshToken().orEmpty()
                )
                _currentUserState.value = user
                Result.success(user)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kapak fotoğrafı kaldırılamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getMyBadges(): Result<List<Badge>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getMyBadges()
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Rozetler alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getMyGamificationSummary(): Result<GamificationSummary> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getMyGamificationSummary()
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Seviye bilgisi alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun markBadgeSeen(badgeId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.markBadgeSeen(badgeId)
            if (response.success) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Rozet güncellenemedi.")))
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

    override suspend fun getOutgoingInvitations(): Result<List<EventInvitation>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getOutgoingInvitations()
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Gönderilen davetler alınamadı.")))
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

    override suspend fun cancelInvitation(invitationId: String): Result<EventInvitation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.cancelInvitation(invitationId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Davet iptal edilemedi.")))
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

    override suspend fun inviteUsersToEvent(eventId: String, userIds: List<String>, message: String?): Result<List<EventInvitation>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.inviteUsersToEvent(eventId, CreateEventInvitesRequestDto(userIds = userIds, message = message))
            if (response.success && response.data != null) {
                Result.success(response.data.items.orEmpty().map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Davetler gönderilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun createEventShareLink(eventId: String, message: String?): Result<EventShareLink> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.createEventShareLink(eventId, CreateEventShareLinkRequestDto(message))
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Paylaşım linki oluşturulamadı.")))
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

    override suspend fun createVenue(venue: Venue, proofBytes: ByteArray?, proofFileName: String?, proofDocumentType: String?, proofExpiresAt: String?): Result<Venue> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            val response = apiService.createVenue(venue.toCreateVenueRequestDto())
            if (!response.success || response.data == null) {
                return Result.failure(Exception(getApiErrorMessage(response, "Mekan olusturulamadi.")))
            }

            val created = response.data.toDomain()
            val finalVenue = if (proofBytes != null && !proofFileName.isNullOrBlank()) {
                val proofResponse = apiService.uploadVenueOwnershipProof(created.id, proofDocumentType, proofExpiresAt, createOwnershipProofPart(proofBytes, proofFileName))
                if (proofResponse.success && proofResponse.data != null) {
                    proofResponse.data.toDomain()
                } else {
                    created
                }
            } else {
                created
            }

            _venuesState.update { current -> listOf(finalVenue) + current.filterNot { it.id == finalVenue.id } }
            Result.success(finalVenue)
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun uploadVenueOwnershipProof(venueId: String, proofBytes: ByteArray, proofFileName: String, documentType: String?, expiresAt: String?): Result<Venue> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            val response = apiService.uploadVenueOwnershipProof(
                venueId,
                documentType,
                expiresAt,
                createOwnershipProofPart(proofBytes, proofFileName.ifBlank { "ownership-proof.jpg" })
            )
            if (response.success && response.data != null) {
                val venue = response.data.toDomain()
                _venuesState.update { current -> listOf(venue) + current.filterNot { it.id == venue.id } }
                Result.success(venue)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Kanıt yüklenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    private fun createOwnershipProofPart(bytes: ByteArray, fileName: String): MultipartBody.Part {
        val contentType = when (fileName.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            else -> "application/octet-stream"
        }
        return MultipartBody.Part.createFormData("file", fileName, bytes.toRequestBody(contentType.toMediaType()))
    }

    override suspend fun getAdminVenues(status: String?): Result<List<Venue>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            val response = apiService.getAdminVenues(status = status)
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Admin mekan listesi alinamadi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun downloadVenueOwnershipProof(venueId: String): Result<ByteArray> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            Result.success(apiService.downloadVenueOwnershipProof(venueId).bytes())
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun approveAdminVenue(venueId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            val response = apiService.approveAdminVenue(venueId)
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Mekan onaylanamadi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun rejectAdminVenue(venueId: String, reason: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            val response = apiService.rejectAdminVenue(venueId, RejectVenueRequestDto(reason))
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Mekan reddedilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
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
                val finalReservation = response.data.toDomain(currentUserId)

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

    override suspend fun getReservationDetail(reservationId: String): Result<com.example.domain.model.ReservationDetail> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.getReservationDetail(reservationId)
            if (response.success && response.data != null) {
                val userId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                Result.success(response.data.toDomain(userId))
            } else Result.failure(Exception(getApiErrorMessage(response, "Rezervasyon detayi alinamadi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun cancelReservation(reservationId: String): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.cancelReservation(reservationId)
            if (response.success && response.data != null) {
                val userId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                val reservation = response.data.toDomain(userId)
                _reservationsState.update { current -> current.map { if (it.id == reservation.id) reservation else it } }
                Result.success(reservation)
            } else Result.failure(Exception(getApiErrorMessage(response, "Rezervasyon iptal edilemedi.")))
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

    override suspend fun setVenueFavorite(venueId: String, favorite: Boolean): Result<Venue> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.setVenueFavorite(venueId, favorite)
            if (response.success && response.data != null) {
                val venue = response.data.toDomain()
                _venuesState.update { current -> current.map { if (it.id == venue.id) venue else it } }
                Result.success(venue)
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Mekan favorisi guncellenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getVenueAvailability(venueId: String, date: String): Result<List<VenueSlot>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.getVenueAvailability(venueId, date)
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Musait saatler alinamadi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun createVenueOwnerSlotSchedule(venueId: String, date: String, opensAt: String, closesAt: String, price: Double, weekendMultiplier: Double, eveningMultiplier: Double, eveningStartsAt: String?): Result<List<VenueSlot>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.createVenueOwnerSlotSchedule(
                venueId,
                com.example.data.api.CreateVenueSlotScheduleRequestDto(
                    startDate = date,
                    endDate = date,
                    opensAt = opensAt,
                    closesAt = closesAt,
                    slotMinutes = 60,
                    price = price,
                    weekendMultiplier = weekendMultiplier,
                    eveningMultiplier = eveningMultiplier,
                    eveningStartsAt = eveningStartsAt
                )
            )
            if (response.success && response.data != null) {
                Result.success(response.data.map { it.toDomain() })
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Calisma saati slotlari olusturulamadi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun copyVenueOwnerSlotSchedule(venueId: String, sourceWeekStart: String, targetWeekStart: String): Result<List<VenueSlot>> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.copyVenueOwnerSlotSchedule(venueId, com.example.data.api.CopyVenueSlotScheduleRequestDto(sourceWeekStart, targetWeekStart))
            if (response.success && response.data != null) Result.success(response.data.map { it.toDomain() })
            else Result.failure(Exception(getApiErrorMessage(response, "Haftalik slot takvimi kopyalanamadi.")))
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

    override suspend fun markVenueOwnerReservationNoShow(reservationId: String, note: String?): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            val response = apiService.markVenueOwnerReservationNoShow(
                reservationId,
                com.example.data.api.MarkVenueOwnerReservationNoShowRequestDto(note)
            )
            if (response.success && response.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                Result.success(response.data.toDomain(currentUserId))
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "No-show kaydi acilamadi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun manualRefundVenueOwnerReservation(reservationId: String, amount: Double, reason: String?): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))

        return try {
            val response = apiService.manualRefundVenueOwnerReservation(
                reservationId,
                com.example.data.api.ManualRefundVenueOwnerReservationRequestDto(amount, reason)
            )
            if (response.success && response.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                Result.success(response.data.toDomain(currentUserId))
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Manuel iade islenemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun checkInVenueOwnerReservation(reservationId: String, entryCode: String): Result<Reservation> {
        if (apiService == null) return Result.failure(Exception("Servis aktif degil."))
        return try {
            val response = apiService.checkInVenueOwnerReservation(
                reservationId,
                com.example.data.api.CheckInVenueOwnerReservationRequestDto(entryCode)
            )
            if (response.success && response.data != null) {
                val currentUserId = sessionManager?.userFlow?.firstOrNull()?.id.orEmpty()
                Result.success(response.data.toDomain(currentUserId))
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Giris kodu dogrulanamadi.")))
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

    override suspend fun createReview(reviewedUserId: String?, venueId: String?, eventId: String?, reservationId: String?, rating: Int, comment: String): NetworkResult<Review> {
        return try {
            val response = apiService?.createReview(CreateReviewRequestDto(reviewedUserId, venueId, eventId, reservationId, rating, comment))
            if (response?.success == true && response.data != null) {
                NetworkResult.Success(response.data.toReviewDomain())
            } else {
                NetworkResult.Error(response?.message ?: "Yorum yapılamadı.")
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun getMotorRideDetail(eventId: String): Result<MotorRideDetail> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getMotorRideDetail(eventId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Motor sürüşü detayı alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun joinMotorRideProfile(eventId: String, request: JoinMotorRideRequest): Result<MotorRideParticipantProfile> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.joinMotorRideProfile(eventId, request.toDto())
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Motor profili kaydedilemedi.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun startMotorRideBriefing(eventId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.startMotorRideBriefing(eventId)
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Brifing başlatılamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun startMotorRide(eventId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.startMotorRide(eventId)
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Sürüş başlatılamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun completeMotorRide(eventId: String, force: Boolean): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.completeMotorRide(
                eventId,
                com.example.data.api.CompleteMotorRideRequestDto(force = force)
            )
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Sürüş tamamlanamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun sendMotorRideLocationPing(
        eventId: String,
        latitude: Double,
        longitude: Double,
        speedKmh: Double?,
        accuracyMeters: Double?
    ): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.sendMotorRideLocationPing(
                eventId,
                com.example.data.api.MotorRideLocationPingRequestDto(
                    latitude = latitude,
                    longitude = longitude,
                    speedKmh = speedKmh,
                    accuracyMeters = accuracyMeters
                )
            )
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Konum gönderilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun sendMotorRideGeofenceEvent(
        eventId: String,
        eventType: String,
        restStopId: String?,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.sendMotorRideGeofenceEvent(
                eventId,
                com.example.data.api.MotorRideGeofenceEventRequestDto(
                    eventType = eventType,
                    restStopId = restStopId,
                    latitude = latitude,
                    longitude = longitude
                )
            )
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Geofence olayı gönderilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getMotorRideLiveStatus(eventId: String): Result<LiveStatus> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getMotorRideLiveStatus(eventId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Canlı durum alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getMotorRideCompletionSummary(eventId: String): Result<CompletionSummary> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getMotorRideCompletionSummary(eventId)
            if (response.success && response.data != null) {
                Result.success(response.data.toDomain())
            } else {
                Result.failure(Exception(getApiErrorMessage(response, "Tamamlanma özeti alınamadı.")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getFootActivityDetail(eventId: String): Result<FootActivityDetail> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getFootActivityDetail(eventId)
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Yürüyüş/koşu detayı alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun joinFootActivityProfile(eventId: String, request: JoinFootActivityRequest): Result<FootActivityParticipantProfile> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.joinFootActivityProfile(eventId, request.toDto())
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Katılım profili kaydedilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun startFootActivityBriefing(eventId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.startFootActivityBriefing(eventId)
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Brifing başlatılamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun startFootActivity(eventId: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.startFootActivity(eventId)
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Etkinlik başlatılamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun completeFootActivity(eventId: String, force: Boolean): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.completeFootActivity(eventId, com.example.data.api.CompleteFootActivityRequestDto(force = force))
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Etkinlik tamamlanamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun sendFootActivityLocationPing(
        eventId: String,
        latitude: Double,
        longitude: Double,
        speedKmh: Double?,
        accuracyMeters: Double?
    ): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.sendFootActivityLocationPing(
                eventId,
                com.example.data.api.FootActivityLocationPingRequestDto(
                    latitude = latitude,
                    longitude = longitude,
                    speedKmh = speedKmh,
                    accuracyMeters = accuracyMeters
                )
            )
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Konum gönderilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun sendFootActivityGeofenceEvent(
        eventId: String,
        eventType: String,
        restStopId: String?,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.sendFootActivityGeofenceEvent(
                eventId,
                com.example.data.api.FootActivityGeofenceEventRequestDto(
                    eventType = eventType,
                    restStopId = restStopId,
                    latitude = latitude,
                    longitude = longitude
                )
            )
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Geofence olayı gönderilemedi.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getFootActivityLiveStatus(eventId: String): Result<FootActivityLiveStatus> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getFootActivityLiveStatus(eventId)
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Canlı durum alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getFootActivityCompletionSummary(eventId: String): Result<CompletionSummary> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getFootActivityCompletionSummary(eventId)
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Tamamlanma özeti alınamadı.")))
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

    override suspend fun getPremiumSummary(): Result<PremiumSummary> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getPremiumSummary()
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Premium bilgisi alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getRouteEventAccess(): Result<RouteEventAccess> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getRouteEventAccess()
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Rota erişimi alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun getClubPremiumSummary(clubId: String): Result<com.example.domain.model.ClubPremiumSummary> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getClubPremiumSummary(clubId)
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Kulüp premium bilgisi alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun mockSubscribe(planCode: String): Result<Unit> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.mockSubscribe(MockSubscribeRequestDto(planCode))
            if (response.success) Result.success(Unit)
            else Result.failure(Exception(getApiErrorMessage(response, "Mock abonelik başarısız.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }

    override suspend fun startTrPosPremiumPayment(planCode:String,billingPeriod:String,cardHolder:String,cardNumber:String,expMonth:String,expYear:String,cv2:String):Result<String>{
        if(apiService==null)return Result.failure(Exception("Servis aktif degil."))
        return try{val response=apiService.startTrPosPremiumPayment(com.example.data.api.StartTrPosPremiumPaymentRequestDto(planCode,billingPeriod,cardHolder,cardNumber,expMonth,expYear,cv2));if(response.success&&response.data!=null)Result.success(response.data.htmlContent)else Result.failure(Exception(getApiErrorMessage(response,"TRPOS premium odeme sayfasi alinamadi.")))}catch(e:Exception){Result.failure(Exception(ApiCallHandler.parseException(e)))}
    }

    override suspend fun getEventOrganizerPremium(eventId: String): Result<EventOrganizerPremiumCapabilities> {
        if (apiService == null) return Result.failure(Exception("Servis aktif değil."))
        return try {
            val response = apiService.getEventOrganizerPremium(eventId)
            if (response.success && response.data != null) Result.success(response.data.toDomain())
            else Result.failure(Exception(getApiErrorMessage(response, "Organizatör premium bilgisi alınamadı.")))
        } catch (e: Exception) {
            Result.failure(Exception(ApiCallHandler.parseException(e)))
        }
    }
}
