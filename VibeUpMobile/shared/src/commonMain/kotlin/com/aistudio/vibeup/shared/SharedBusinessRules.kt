package com.aistudio.vibeup.shared

data class SharedFeatureAccessDecision(
    val featureCode: String,
    val isUnlocked: Boolean,
    val isLimitReached: Boolean = false,
    val used: Int? = null,
    val limit: Int? = null,
    val remaining: Int? = null,
    val reason: String,
    val upgradeHint: String? = null
)

data class SharedReservationActionDecision(
    val action: String,
    val isAllowed: Boolean,
    val label: String,
    val reason: String? = null,
    val isPrimary: Boolean = false
)

data class SharedAdminInboxItem(
    val venueId: String,
    val venueName: String,
    val score: Int,
    val riskLabel: String,
    val priority: Int,
    val nextAction: String
)

object PremiumAccessPolicy {
    fun decide(summary: SharedPremiumSummary, featureCode: String): SharedFeatureAccessDecision {
        val normalizedCode = featureCode.trim()
        val entitlement = summary.entitlements[normalizedCode]
        val usage = summary.usage.firstOrNull { it.featureCode == normalizedCode }
        val entitlementEnabled = entitlement.isEnabledFlag()
        val activePaidPlan = summary.currentPlan.status.equals("active", ignoreCase = true) &&
            !summary.currentPlan.code.equals("free", ignoreCase = true)
        val usageUnlocked = usage?.let { it.limit == null || it.limit > 0 || it.remaining == null || it.remaining > 0 } == true
        val isLimitReached = usage?.let { it.limit != null && it.remaining != null && it.remaining <= 0 } == true
        val unlocked = (entitlementEnabled || usageUnlocked || activePaidPlan) && !isLimitReached

        val reason = when {
            isLimitReached -> "Limit doldu"
            unlocked -> "Kullanim acik"
            else -> "Premium ile acilir"
        }

        return SharedFeatureAccessDecision(
            featureCode = normalizedCode,
            isUnlocked = unlocked,
            isLimitReached = isLimitReached,
            used = usage?.used,
            limit = usage?.limit,
            remaining = usage?.remaining,
            reason = reason,
            upgradeHint = if (unlocked) null else "Bu ozellik icin Premium plan gerekir."
        )
    }

    fun unlockedFeatureCount(summary: SharedPremiumSummary): Int {
        val entitlementCodes = summary.entitlements.keys
        val usageCodes = summary.usage.map { it.featureCode }
        return (entitlementCodes + usageCodes)
            .distinct()
            .count { decide(summary, it).isUnlocked }
    }

    private fun String?.isEnabledFlag(): Boolean = when (this?.trim()?.lowercase()) {
        "true", "1", "yes", "enabled", "active", "unlimited" -> true
        else -> false
    }
}

object ReservationOperationsPolicy {
    fun actions(detail: SharedReservationDetail): List<SharedReservationActionDecision> = listOf(
        SharedReservationActionDecision(
            action = "check_in",
            isAllowed = detail.canCheckIn,
            label = "QR giris",
            reason = if (detail.canCheckIn) null else "Check-in zamani veya yetkisi uygun degil.",
            isPrimary = detail.canCheckIn
        ),
        SharedReservationActionDecision(
            action = "complete",
            isAllowed = detail.canComplete,
            label = "Tamamla",
            reason = if (detail.canComplete) null else "Sadece aktif rezervasyon tamamlanabilir.",
            isPrimary = !detail.canCheckIn && detail.canComplete
        ),
        SharedReservationActionDecision(
            action = "collect_remaining",
            isAllowed = detail.canCollectRemainingPayment && detail.remainingAmount > 0,
            label = "Kalan odeme",
            reason = if (detail.remainingAmount > 0) null else "Kalan odeme yok."
        ),
        SharedReservationActionDecision(
            action = "no_show",
            isAllowed = detail.canMarkNoShow,
            label = "Gelmedi isaretle",
            reason = if (detail.canMarkNoShow) null else "No-show islemi su an uygun degil."
        ),
        SharedReservationActionDecision(
            action = "refund",
            isAllowed = detail.canManualRefund,
            label = "Iade",
            reason = if (detail.canManualRefund) null else "Manuel iade yetkisi yok."
        ),
        SharedReservationActionDecision(
            action = "cancel",
            isAllowed = detail.canCancel,
            label = "Iptal et",
            reason = if (detail.canCancel) null else "Bu rezervasyon iptal edilemez."
        ),
        SharedReservationActionDecision(
            action = "review",
            isAllowed = detail.canReview,
            label = "Degerlendir",
            reason = if (detail.canReview) null else "Degerlendirme icin tamamlanmis rezervasyon gerekir."
        )
    )

    fun primaryAction(detail: SharedReservationDetail): SharedReservationActionDecision? =
        actions(detail).firstOrNull { it.isAllowed && it.isPrimary } ?: actions(detail).firstOrNull { it.isAllowed }

    fun actions(operation: SharedOwnerReservationOperation): List<SharedReservationActionDecision> = listOf(
        SharedReservationActionDecision(
            action = "collect_remaining",
            isAllowed = operation.canCollectRemainingPayment && operation.remainingAmount > 0,
            label = "Kalani tahsil et",
            reason = if (operation.remainingAmount > 0) null else "Kalan odeme yok.",
            isPrimary = operation.canCollectRemainingPayment && operation.remainingAmount > 0
        ),
        SharedReservationActionDecision(
            action = "complete",
            isAllowed = operation.canComplete,
            label = "Tamamlandi",
            reason = if (operation.canComplete) null else "Sadece aktif rezervasyon tamamlanabilir.",
            isPrimary = !operation.canCollectRemainingPayment && operation.canComplete
        ),
        SharedReservationActionDecision(
            action = "no_show",
            isAllowed = operation.canMarkNoShow,
            label = "No-show",
            reason = if (operation.canMarkNoShow) null else "No-show islemi su an uygun degil."
        ),
        SharedReservationActionDecision(
            action = "refund",
            isAllowed = operation.canManualRefund,
            label = "Manuel iade",
            reason = if (operation.canManualRefund) null else "Manuel iade yetkisi yok."
        ),
        SharedReservationActionDecision(
            action = "cancel",
            isAllowed = operation.canCancel,
            label = if (operation.refundAmount > 0) "Iptal et ve iadeyi isle" else "Rezervasyonu iptal et",
            reason = if (operation.canCancel) null else "Bu rezervasyon iptal edilemez."
        )
    )

    fun primaryAction(operation: SharedOwnerReservationOperation): SharedReservationActionDecision? =
        actions(operation).firstOrNull { it.isAllowed && it.isPrimary } ?: actions(operation).firstOrNull { it.isAllowed }
}

object AdminInboxPolicy {
    fun item(venue: SharedAdminVenueReview, venueId: String, venueName: String): SharedAdminInboxItem {
        val score = AdminVenueReviewScorer.score(venue)
        val risk = AdminVenueReviewScorer.riskLabel(venue)
        val priority = when {
            !venue.hasOwnershipProof -> 100
            venue.address.isBlank() || venue.latitude == 0.0 || venue.longitude == 0.0 -> 80
            score < 60 -> 60
            score < 80 -> 40
            else -> 20
        }
        val nextAction = when {
            !venue.hasOwnershipProof -> "Sahiplik kaniti iste"
            venue.address.isBlank() || venue.latitude == 0.0 || venue.longitude == 0.0 -> "Konum bilgisini dogrula"
            venue.description.length < 30 -> "Aciklama zenginlestirme iste"
            venue.pricePerHour <= 0 -> "Fiyat bilgisini tamamlat"
            else -> "Onay icin son kontrol"
        }

        return SharedAdminInboxItem(
            venueId = venueId,
            venueName = venueName,
            score = score,
            riskLabel = risk,
            priority = priority,
            nextAction = nextAction
        )
    }

    fun sort(items: List<SharedAdminInboxItem>): List<SharedAdminInboxItem> =
        items.sortedWith(compareByDescending<SharedAdminInboxItem> { it.priority }.thenBy { it.venueName.lowercase() })
}
