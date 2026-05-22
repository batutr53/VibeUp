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

    // Events
    val eventsState: StateFlow<List<Event>>
    suspend fun getEventById(eventId: String): Event?
    suspend fun createEvent(event: Event): Result<Event>
    suspend fun joinEvent(eventId: String, userId: String): Result<Event>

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

    suspend fun refresh(): Result<Unit>
}
