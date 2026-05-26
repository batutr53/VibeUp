package com.example.domain.repository

import com.example.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AppRepository {
    // Session / Auth
    val currentUserState: StateFlow<User?>
    suspend fun login(emailOrPhone: String, password: String): Result<User>
    suspend fun register(fullName: String, email: String, phone: String, password: String): Result<User>
    suspend fun logout(): Result<Unit>
    suspend fun updateProfile(user: User): Result<Unit>
    suspend fun updateAvatar(byteArray: ByteArray, fileName: String): Result<User>
    suspend fun registerDevice(): Result<Unit>
    suspend fun unregisterDevice(): Result<Unit>

    // Events
    val eventsState: StateFlow<List<Event>>
    suspend fun getEventById(eventId: String): Event?
    suspend fun createEvent(event: Event): Result<Event>
    suspend fun updateEventCover(eventId: String, byteArray: ByteArray, fileName: String): Result<Event>
    suspend fun joinEvent(eventId: String, userId: String): Result<Event>
    suspend fun joinEventWaitlist(eventId: String): Result<Event>
    suspend fun leaveEventWaitlist(eventId: String): Result<Event>
    suspend fun searchUsers(query: String, page: Int = 1, pageSize: Int = 20): Result<List<User>>
    suspend fun getMyInvitations(): Result<List<EventInvitation>>
    suspend fun acceptInvitation(invitationId: String): Result<EventInvitation>
    suspend fun declineInvitation(invitationId: String): Result<EventInvitation>
    suspend fun inviteToEvent(eventId: String, invitedUserId: String, message: String?): Result<EventInvitation>

    // Teams
    val teamsState: StateFlow<List<Team>>
    suspend fun getTeamById(teamId: String): Team?
    suspend fun createTeam(team: Team): Result<Team>
    suspend fun joinTeam(teamId: String, userId: String): Result<Team>
    suspend fun challengeTeam(teamId: String, text: String): Result<Unit>

    // Venues & Reservations
    val venuesState: StateFlow<List<Venue>>
    val reservationsState: StateFlow<List<Reservation>>
    suspend fun getVenueById(venueId: String): Venue?
    suspend fun createReservation(
        venueId: String,
        slotId: String,
        eventId: String? = null
    ): Result<Reservation>
    suspend fun getVenueOwnerDashboard(): Result<VenueOwnerDashboard>
    suspend fun getVenueOwnerReservations(
        venueId: String? = null,
        status: String? = null,
        date: String? = null,
        onlyUpcoming: Boolean? = null
    ): Result<List<VenueOwnerReservationOperation>>
    suspend fun getVenueOwnerCalendar(year: Int, month: Int): Result<List<VenueOwnerCalendarDay>>
    suspend fun getVenueOwnerSlots(venueId: String, date: String? = null): Result<List<VenueSlot>>
    suspend fun createVenueOwnerSlot(venueId: String, startTimeIso: String, endTimeIso: String, price: Double): Result<List<VenueSlot>>
    suspend fun setVenueOwnerSlotAvailability(slotId: String, isAvailable: Boolean): Result<List<VenueSlot>>
    suspend fun cancelVenueOwnerReservation(reservationId: String, reason: String?): Result<Reservation>
    suspend fun collectVenueOwnerRemainingPayment(reservationId: String): Result<Reservation>
    suspend fun completeVenueOwnerReservation(reservationId: String): Result<Reservation>
    suspend fun refreshNearby(latitude: Double, longitude: Double, radiusKm: Double = 20.0): Result<Unit>

    suspend fun refresh(): Result<Unit>

    // Reviews
    suspend fun getVenueReviews(venueId: String): NetworkResult<List<Review>>
    suspend fun createReview(reviewedUserId: String?, venueId: String?, eventId: String?, rating: Int, comment: String): NetworkResult<Review>
}
