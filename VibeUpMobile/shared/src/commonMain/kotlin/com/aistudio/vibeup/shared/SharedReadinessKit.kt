package com.aistudio.vibeup.shared

data class SharedReadinessMetric(
    val title: String,
    val value: String,
    val status: String,
    val detail: String
)

data class SharedReadinessSnapshot(
    val title: String,
    val subtitle: String,
    val metrics: List<SharedReadinessMetric>
)

object VibeUpReadinessKit {
    fun demoSnapshot(): SharedReadinessSnapshot {
        val premiumSummary = SharedPremiumSummary(
            currentPlan = SharedCurrentPremiumPlan(
                code = "pro",
                name = "Pro",
                status = "Active",
                startedAt = "2026-06-01"
            ),
            availablePlans = emptyList(),
            usage = listOf(
                SharedPremiumUsageItem(
                    featureCode = "event.bulk_invite.monthly_limit",
                    used = 6,
                    limit = 20,
                    period = "Monthly",
                    remaining = 14
                )
            ),
            entitlements = mapOf(
                "event.qr_checkin" to "true",
                "ai.event_assistant" to "true"
            )
        )
        val premiumDecision = PremiumAccessPolicy.decide(premiumSummary, "event.qr_checkin")

        val ownerOperation = SharedOwnerReservationOperation(
            id = "reservation-1",
            venueId = "venue-1",
            venueName = "Moda Arena",
            customerUserId = "user-1",
            customerFullName = "Demo User",
            startTime = "19:00",
            endTime = "20:00",
            totalAmount = 1200.0,
            depositAmount = 400.0,
            remainingAmount = 800.0,
            status = "Confirmed",
            paymentStatus = "DepositPaid",
            isToday = true,
            isUpcoming = true,
            canCancel = true,
            canCollectRemainingPayment = true,
            canComplete = true,
            canMarkNoShow = true,
            canManualRefund = true,
            isFullyPaid = false,
            refundAmount = 400.0,
            refundedAmount = 0.0,
            operationHint = "Remaining payment should be collected at venue."
        )
        val primaryAction = ReservationOperationsPolicy.primaryAction(ownerOperation)

        val adminItem = AdminInboxPolicy.item(
            venue = SharedAdminVenueReview(
                hasOwnershipProof = true,
                address = "Kadikoy, Istanbul",
                latitude = 41.0,
                longitude = 29.0,
                description = "Well described venue with ownership proof and clear pricing.",
                pricePerHour = 1200.0,
                ownershipProofDocumentType = "Contract",
                ownershipProofExpiresAt = "2027-01-01"
            ),
            venueId = "venue-1",
            venueName = "Moda Arena"
        )

        val venueQuality = VenueQualityScorer.score(
            SharedVenue(
                id = "venue-1",
                name = "Moda Arena",
                isVerified = true,
                hasOwnershipProof = true,
                totalSlots = 18,
                reservedSlots = 10,
                pricePerHour = 1200.0,
                occupancyRate = 56.0,
                upcomingReservationCount = 7
            )
        )

        return SharedReadinessSnapshot(
            title = "VibeUp Shared Ready",
            subtitle = "Android and iOS can render the same product decisions.",
            metrics = listOf(
                SharedReadinessMetric(
                    title = "Premium",
                    value = premiumDecision.reason,
                    status = if (premiumDecision.isUnlocked) "ready" else "locked",
                    detail = premiumDecision.featureCode
                ),
                SharedReadinessMetric(
                    title = "Reservation",
                    value = primaryAction?.label ?: "No action",
                    status = if (primaryAction != null) "ready" else "idle",
                    detail = ownerOperation.operationHint
                ),
                SharedReadinessMetric(
                    title = "Admin Inbox",
                    value = adminItem.nextAction,
                    status = "priority ${adminItem.priority}",
                    detail = adminItem.riskLabel
                ),
                SharedReadinessMetric(
                    title = "Venue Quality",
                    value = "${venueQuality.score}/100",
                    status = venueQuality.label,
                    detail = venueQuality.strongSignals.joinToString(", ")
                )
            )
        )
    }
}
