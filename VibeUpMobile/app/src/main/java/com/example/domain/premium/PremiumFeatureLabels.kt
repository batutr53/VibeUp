package com.example.domain.premium

object PremiumFeatureLabels {

    private val featureNames = mapOf(
        "profile.visitors" to "Profil ziyaretçileri",
        "profile.boost" to "Profil öne çıkarma",
        "profile.theme" to "Profil teması",
        "profile.badge_showcase" to "Rozet vitrini",
        "discovery.advanced_filters" to "Gelişmiş keşif filtreleri",
        "notification.favorite_alerts" to "Favori bildirimleri",
        "event.create" to "Etkinlik oluşturma",
        "event.create.monthly_limit" to "Aylık etkinlik oluşturma",
        "event.max_participants" to "Maksimum katılımcı",
        "event.qr_checkin" to "QR check-in",
        "event.waitlist" to "Bekleme listesi",
        "event.approval_required" to "Katılım onayı",
        "event.bulk_invite" to "Toplu davet",
        "event.bulk_invite.monthly_limit" to "Aylık toplu davet",
        "event.bulk_announcement" to "Toplu duyuru",
        "event.bulk_announcement.monthly_limit" to "Aylık toplu duyuru",
        "event.advanced_stats" to "Gelişmiş istatistikler",
        "event.no_show_analysis" to "Katılmama analizi",
        "event.participant_export" to "Katılımcı dışa aktarma",
        "event.post_event_report" to "Etkinlik sonrası rapor",
        "event.boost" to "Etkinlik öne çıkarma",
        "event.public_share_page" to "Herkese açık paylaşım sayfası",
        "event.map_route" to "Harita ve rota etkinliği",
        "club.create" to "Kulüp oluşturma",
        "club.max_members" to "Maksimum üye sayısı",
        "club.roles" to "Kulüp rolleri",
        "club.analytics" to "Kulüp analitiği",
        "club.verified_badge" to "Doğrulanmış kulüp rozeti",
        "club.custom_slug" to "Özel kulüp adresi",
        "club.bulk_announcement" to "Kulüp toplu duyuru",
        "club.polls" to "Kulüp anketleri",
        "club.album" to "Kulüp albümü",
        "club.boost" to "Kulüp öne çıkarma",
        "ai.event_assistant" to "AI etkinlik asistanı",
        "ai.announcement_writer" to "AI duyuru yazarı",
        "ai.recommendations" to "AI önerileri",
        "ai.moderation" to "AI moderasyon",
        "ai.monthly_credits" to "Aylık AI kredisi",
        "story.monthly_limit" to "Aylık hikaye",
        "post.monthly_limit" to "Aylık gönderi",
        "media.storage_limit" to "Medya depolama",
        "chat.advanced_controls" to "Gelişmiş sohbet kontrolleri"
    )

    fun featureName(code: String): String {
        featureNames[code]?.let { return it }
        return code
            .replace('.', ' ')
            .replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word -> word.replaceFirstChar { ch -> ch.uppercase() } }
    }

    fun periodLabel(period: String): String = when (period.trim().lowercase()) {
        "monthly" -> "Aylık"
        "daily" -> "Günlük"
        "weekly" -> "Haftalık"
        "yearly" -> "Yıllık"
        "lifetime" -> "Süresiz"
        else -> period.replaceFirstChar { it.uppercase() }
    }

    fun planStatusLabel(status: String): String = when (status.trim().lowercase()) {
        "active" -> "Aktif"
        "inactive" -> "Pasif"
        "expired" -> "Süresi doldu"
        "cancelled", "canceled" -> "İptal edildi"
        "trial" -> "Deneme"
        "pending" -> "Beklemede"
        else -> status.replaceFirstChar { it.uppercase() }
    }
}
