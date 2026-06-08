package com.aistudio.vibeup.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SharedBusinessRulesTest {
    @Test
    fun premiumPolicyUnlocksEnabledEntitlement() {
        val summary = premiumSummary(
            entitlements = mapOf("event.qr_checkin" to "true")
        )

        val decision = PremiumAccessPolicy.decide(summary, "event.qr_checkin")

        assertTrue(decision.isUnlocked)
        assertEquals("Kullanim acik", decision.reason)
    }

    @Test
    fun premiumPolicyLocksReachedUsageLimit() {
        val summary = premiumSummary(
            usage = listOf(
                SharedPremiumUsageItem(
                    featureCode = "event.bulk_invite.monthly_limit",
                    used = 10,
                    limit = 10,
                    period = "Monthly",
                    remaining = 0
                )
            )
        )

        val decision = PremiumAccessPolicy.decide(summary, "event.bulk_invite.monthly_limit")

        assertFalse(decision.isUnlocked)
        assertTrue(decision.isLimitReached)
        assertEquals("Limit doldu", decision.reason)
    }

    @Test
    fun premiumPolicyUnlocksActivePaidPlanFeatureWhenEntitlementIsMissing() {
        val summary = premiumSummary(
            currentPlanCode = "plus",
            currentPlanName = "VibeUp Premium",
            currentPlanStatus = "Active"
        )

        val decision = PremiumAccessPolicy.decide(summary, "post.monthly_limit")

        assertTrue(decision.isUnlocked)
        assertEquals("Kullanim acik", decision.reason)
    }

    @Test
    fun reservationPolicyChoosesCheckInAsPrimaryAction() {
        val detail = reservationDetail(canCheckIn = true, canComplete = true)

        val primary = ReservationOperationsPolicy.primaryAction(detail)

        assertNotNull(primary)
        assertEquals("check_in", primary.action)
        assertTrue(primary.isAllowed)
    }

    @Test
    fun ownerReservationPolicyChoosesCollectionBeforeCompletion() {
        val operation = ownerReservationOperation(
            canCollectRemainingPayment = true,
            canComplete = true,
            remainingAmount = 500.0
        )

        val primary = ReservationOperationsPolicy.primaryAction(operation)

        assertNotNull(primary)
        assertEquals("collect_remaining", primary.action)
        assertTrue(primary.isPrimary)
    }

    @Test
    fun adminInboxSortsHighestRiskFirst() {
        val risky = AdminInboxPolicy.item(
            venue = adminVenue(hasOwnershipProof = false),
            venueId = "risky",
            venueName = "B Saha"
        )
        val ready = AdminInboxPolicy.item(
            venue = adminVenue(hasOwnershipProof = true),
            venueId = "ready",
            venueName = "A Saha"
        )

        val sorted = AdminInboxPolicy.sort(listOf(ready, risky))

        assertEquals("risky", sorted.first().venueId)
        assertEquals("Sahiplik kaniti iste", sorted.first().nextAction)
    }

    private fun premiumSummary(
        currentPlanCode: String = "free",
        currentPlanName: String = "Free",
        currentPlanStatus: String = "Active",
        usage: List<SharedPremiumUsageItem> = emptyList(),
        entitlements: Map<String, String?> = emptyMap()
    ): SharedPremiumSummary = SharedPremiumSummary(
        currentPlan = SharedCurrentPremiumPlan(
            code = currentPlanCode,
            name = currentPlanName,
            status = currentPlanStatus,
            startedAt = "2026-06-01"
        ),
        availablePlans = emptyList(),
        usage = usage,
        entitlements = entitlements
    )

    private fun reservationDetail(
        canCheckIn: Boolean = false,
        canComplete: Boolean = false
    ): SharedReservationDetail = SharedReservationDetail(
        reservation = SharedReservation(
            id = "res-1",
            venueId = "venue-1",
            venueName = "Moda Saha",
            userId = "user-1",
            startTime = "19:00",
            endTime = "20:00",
            date = "2026-06-07",
            totalAmount = 1000.0,
            depositAmount = 250.0,
            status = "Onaylandi",
            paymentStatus = "Kapora Odendi"
        ),
        remainingAmount = 750.0,
        isCustomer = false,
        isVenueOwner = true,
        canCancel = true,
        canCollectRemainingPayment = true,
        canComplete = canComplete,
        canMarkNoShow = true,
        canManualRefund = true,
        canCheckIn = canCheckIn,
        canReview = false
    )

    private fun ownerReservationOperation(
        canCollectRemainingPayment: Boolean = false,
        canComplete: Boolean = false,
        remainingAmount: Double = 0.0
    ): SharedOwnerReservationOperation = SharedOwnerReservationOperation(
        id = "owner-res-1",
        venueId = "venue-1",
        venueName = "Moda Saha",
        customerUserId = "user-1",
        customerFullName = "Batuhan",
        startTime = "19:00",
        endTime = "20:00",
        totalAmount = 1000.0,
        depositAmount = 500.0,
        remainingAmount = remainingAmount,
        status = "Onaylandi",
        paymentStatus = "Kapora Odendi",
        isToday = true,
        isUpcoming = true,
        canCancel = true,
        canCollectRemainingPayment = canCollectRemainingPayment,
        canComplete = canComplete,
        canMarkNoShow = true,
        canManualRefund = true,
        isFullyPaid = false,
        refundAmount = 0.0,
        refundedAmount = 0.0,
        operationHint = "Kalan odeme bekliyor."
    )

    private fun adminVenue(hasOwnershipProof: Boolean): SharedAdminVenueReview = SharedAdminVenueReview(
        hasOwnershipProof = hasOwnershipProof,
        address = "Kadikoy",
        latitude = 41.0,
        longitude = 29.0,
        description = "Eksiksiz saha aciklamasi burada yer alir.",
        pricePerHour = 1000.0,
        ownershipProofDocumentType = if (hasOwnershipProof) "Tapu" else null,
        ownershipProofExpiresAt = if (hasOwnershipProof) "2027-01-01" else null
    )
}
