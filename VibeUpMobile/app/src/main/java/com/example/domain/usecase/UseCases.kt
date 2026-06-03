package com.example.domain.usecase

import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.StateFlow

class LoginUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(
        emailOrPhone: String,
        password: String,
        rememberMe: Boolean = true
    ): Result<User> = repository.login(emailOrPhone, password, rememberMe)
}

class RegisterUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(firstName: String, lastName: String, email: String, phone: String, password: String, confirmPassword: String, acceptTerms: Boolean): Result<User> =
        repository.register(firstName, lastName, email, phone, password, confirmPassword, acceptTerms)
}

class LogoutUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.logout()
}

class RegisterDeviceUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.registerDevice()
}

class UnregisterDeviceUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.unregisterDevice()
}

class GetCurrentUserUseCase(private val repository: AppRepository) {
    operator fun invoke(): StateFlow<User?> = repository.currentUserState
}

class GetEventsUseCase(private val repository: AppRepository) {
    operator fun invoke(): StateFlow<List<Event>> = repository.eventsState
}

class GetEventByIdUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String): Event? = repository.getEventById(eventId)
}

class CreateEventUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(
        event: Event,
        motorRideDetail: CreateMotorRideDetail? = null,
        footActivityDetail: CreateFootActivityDetail? = null
    ): Result<Event> = repository.createEvent(event, motorRideDetail, footActivityDetail)
}

class UpdateEventCoverUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String, byteArray: ByteArray, fileName: String): Result<Event> =
        repository.updateEventCover(eventId, byteArray, fileName)
}

class JoinEventUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String, userId: String): Result<Event> =
        repository.joinEvent(eventId, userId)
}

class JoinEventWaitlistUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String): Result<Event> =
        repository.joinEventWaitlist(eventId)
}

class LeaveEventWaitlistUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String): Result<Event> =
        repository.leaveEventWaitlist(eventId)
}

class SearchUsersUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(query: String, page: Int = 1, pageSize: Int = 20): Result<List<User>> =
        repository.searchUsers(query, page, pageSize)
}

class GetMyInvitationsUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(): Result<List<EventInvitation>> = repository.getMyInvitations()
}

class GetOutgoingInvitationsUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(): Result<List<EventInvitation>> = repository.getOutgoingInvitations()
}

class InviteToEventUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String, invitedUserId: String, message: String?): Result<EventInvitation> =
        repository.inviteToEvent(eventId, invitedUserId, message)
}

class InviteUsersToEventUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String, userIds: List<String>, message: String?): Result<List<EventInvitation>> =
        repository.inviteUsersToEvent(eventId, userIds, message)
}

class CreateEventShareLinkUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(eventId: String, message: String? = null): Result<EventShareLink> =
        repository.createEventShareLink(eventId, message)
}

class AcceptInvitationUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(invitationId: String): Result<EventInvitation> = repository.acceptInvitation(invitationId)
}

class DeclineInvitationUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(invitationId: String): Result<EventInvitation> = repository.declineInvitation(invitationId)
}

class CancelInvitationUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(invitationId: String): Result<EventInvitation> = repository.cancelInvitation(invitationId)
}

class GetTeamsUseCase(private val repository: AppRepository) {
    operator fun invoke(): StateFlow<List<Team>> = repository.teamsState
}

class GetTeamByIdUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(teamId: String): Team? = repository.getTeamById(teamId)
}

class CreateTeamUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(team: Team): Result<Team> = repository.createTeam(team)
}

class JoinTeamUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(teamId: String, userId: String): Result<Team> =
        repository.joinTeam(teamId, userId)
}

class ChallengeTeamUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(teamId: String, text: String): Result<Unit> =
        repository.challengeTeam(teamId, text)
}

class GetVenuesUseCase(private val repository: AppRepository) {
    operator fun invoke(): StateFlow<List<Venue>> = repository.venuesState
}

class GetVenueByIdUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(venueId: String): Venue? = repository.getVenueById(venueId)
}

class GetReservationsUseCase(private val repository: AppRepository) {
    operator fun invoke(): StateFlow<List<Reservation>> = repository.reservationsState
}

class CreateReservationUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(
        venueId: String,
        slotId: String,
        eventId: String? = null
    ): Result<Reservation> = repository.createReservation(
        venueId = venueId,
        slotId = slotId,
        eventId = eventId
    )
}

class CreateVenueUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(venue: Venue, proofBytes: ByteArray?, proofFileName: String?, proofDocumentType: String? = null, proofExpiresAt: String? = null): Result<Venue> =
        repository.createVenue(venue, proofBytes, proofFileName, proofDocumentType, proofExpiresAt)
}

class UploadVenueOwnershipProofUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(venueId: String, proofBytes: ByteArray, proofFileName: String, documentType: String? = null, expiresAt: String? = null): Result<Venue> =
        repository.uploadVenueOwnershipProof(venueId, proofBytes, proofFileName, documentType, expiresAt)
}

class GetAdminVenuesUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(status: String? = null): Result<List<Venue>> =
        repository.getAdminVenues(status)
}

class ApproveAdminVenueUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(venueId: String): Result<Unit> =
        repository.approveAdminVenue(venueId)
}

class RejectAdminVenueUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(venueId: String, reason: String): Result<Unit> =
        repository.rejectAdminVenue(venueId, reason)
}

class GetVenueOwnerDashboardUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(): Result<VenueOwnerDashboard> = repository.getVenueOwnerDashboard()
}

class GetVenueOwnerReservationsUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(
        venueId: String? = null,
        status: String? = null,
        date: String? = null,
        onlyUpcoming: Boolean? = null
    ): Result<List<VenueOwnerReservationOperation>> =
        repository.getVenueOwnerReservations(venueId, status, date, onlyUpcoming)
}

class GetVenueOwnerCalendarUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(year: Int, month: Int): Result<List<VenueOwnerCalendarDay>> =
        repository.getVenueOwnerCalendar(year, month)
}

class GetVenueOwnerSlotsUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(venueId: String, date: String? = null): Result<List<VenueSlot>> =
        repository.getVenueOwnerSlots(venueId, date)
}

class CreateVenueOwnerSlotUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(venueId: String, startTimeIso: String, endTimeIso: String, price: Double): Result<List<VenueSlot>> =
        repository.createVenueOwnerSlot(venueId, startTimeIso, endTimeIso, price)
}

class SetVenueOwnerSlotAvailabilityUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(slotId: String, isAvailable: Boolean): Result<List<VenueSlot>> =
        repository.setVenueOwnerSlotAvailability(slotId, isAvailable)
}

class CancelVenueOwnerReservationUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(reservationId: String, reason: String?): Result<Reservation> =
        repository.cancelVenueOwnerReservation(reservationId, reason)
}

class CollectVenueOwnerRemainingPaymentUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(reservationId: String): Result<Reservation> =
        repository.collectVenueOwnerRemainingPayment(reservationId)
}

class CompleteVenueOwnerReservationUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(reservationId: String): Result<Reservation> =
        repository.completeVenueOwnerReservation(reservationId)
}

class MarkVenueOwnerReservationNoShowUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(reservationId: String, note: String?): Result<Reservation> =
        repository.markVenueOwnerReservationNoShow(reservationId, note)
}

class ManualRefundVenueOwnerReservationUseCase(private val repository: AppRepository) {
    suspend operator fun invoke(reservationId: String, amount: Double, reason: String?): Result<Reservation> =
        repository.manualRefundVenueOwnerReservation(reservationId, amount, reason)
}
