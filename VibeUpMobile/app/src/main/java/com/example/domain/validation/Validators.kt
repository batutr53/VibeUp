package com.example.domain.validation

import com.example.domain.model.Venue
import com.example.domain.model.VenueSlot
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

interface ValidationRule<T> {
    fun validate(value: T): ValidationResult
}

object EmailValidator : ValidationRule<String> {
    private val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\$".toRegex()

    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "E-posta adresi zorunludur.")
        }
        if (trimmed.length > 100) {
            return ValidationResult(false, "E-posta adresi en fazla 100 karakter olabilir.")
        }
        if (!EMAIL_REGEX.matches(trimmed)) {
            return ValidationResult(false, "Geçerli bir e-posta adresi giriniz.")
        }
        return ValidationResult(true)
    }
}

object PhoneValidator : ValidationRule<String> {
    fun normalize(rawPhone: String): String {
        // Keeps digits and + sign, removes spaces, dashes, parentheses
        val clean = rawPhone.replace(Regex("[\\s\\-\\(\\)]"), "")
        if (clean.startsWith("0")) {
            return "+90" + clean.substring(1)
        }
        if (clean.length == 10 && !clean.startsWith("+")) {
            return "+90$clean"
        }
        return clean
    }

    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Telefon numarası zorunludur.")
        }
        // Verify no letters
        val digitsOnly = trimmed.replace(Regex("[^0-9]"), "")
        val lettersCount = trimmed.count { it.isLetter() }
        if (lettersCount > 0) {
            return ValidationResult(false, "Telefon numarası sadece rakamlardan oluşmalıdır.")
        }

        val normalized = normalize(trimmed)
        if (!normalized.startsWith("+")) {
            return ValidationResult(false, "Geçerli bir telefon numarası gir. Örnek: 0555 555 55 55")
        }

        val coreDigits = normalized.substring(1) // remove '+'
        if (coreDigits.length < 10 || coreDigits.length > 13) {
            return ValidationResult(false, "Telefon numarası 10 hane veya +90 ile 12-13 karakter olmalıdır.")
        }
        if (coreDigits.length > 15) {
            return ValidationResult(false, "Telefon numarası çok uzun.")
        }
        return ValidationResult(true)
    }
}

object PasswordValidator : ValidationRule<String> {
    override fun validate(value: String): ValidationResult {
        if (value.isEmpty()) {
            return ValidationResult(false, "Şifre zorunludur.")
        }
        if (value.length < 8) {
            return ValidationResult(false, "Şifre en az 8 karakter olmalıdır.")
        }
        if (value.length > 64) {
            return ValidationResult(false, "Şifre en fazla 64 karakter olabilir.")
        }
        if (!value.any { it.isUpperCase() }) {
            return ValidationResult(false, "Şifre en az bir büyük harf içermelidir.")
        }
        if (!value.any { it.isLowerCase() }) {
            return ValidationResult(false, "Şifre en az bir küçük harf içermelidir.")
        }
        if (!value.any { it.isDigit() }) {
            return ValidationResult(false, "Şifre en az bir rakam içermelidir.")
        }
        return ValidationResult(true)
    }
}

object FullNameValidator : ValidationRule<String> {
    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Ad soyad zorunludur.")
        }
        if (trimmed.length < 2) {
            return ValidationResult(false, "Ad soyad en az 2 karakter olmalıdır.")
        }
        if (trimmed.length > 80) {
            return ValidationResult(false, "Ad soyad en fazla 80 karakter olabilir.")
        }
        // Basic check for letters and spaces (common Turkish names)
        val validChars = trimmed.count { it.isLetter() || it.isWhitespace() }
        if (validChars.toDouble() / trimmed.length < 0.8) {
            return ValidationResult(false, "Geçerli bir ad soyad giriniz.")
        }
        return ValidationResult(true)
    }
}

object TitleValidator : ValidationRule<String> {
    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Başlık zorunludur.")
        }
        if (trimmed.length < 3) {
            return ValidationResult(false, "Başlık en az 3 karakter olmalıdır.")
        }
        if (trimmed.length > 80) {
            return ValidationResult(false, "Başlık en fazla 80 karakter olabilir.")
        }
        return ValidationResult(true)
    }
}

object DescriptionValidator : ValidationRule<String> {
    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isNotEmpty() && trimmed.length < 10) {
            return ValidationResult(false, "Lütfen en az 10 karakterlik bir açıklama girin.")
        }
        if (trimmed.length > 500) {
            return ValidationResult(false, "Açıklama en fazla 500 karakter olabilir.")
        }
        return ValidationResult(true)
    }
}

object PriceValidator : ValidationRule<String> {
    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(true) // Free by default
        }
        val normalized = trimmed.replace(",", ".")
        val price = normalized.toDoubleOrNull()
            ?: return ValidationResult(false, "Geçerli bir sayı değeri girin.")
        if (price < 0.0) {
            return ValidationResult(false, "Ücret negatif olamaz.")
        }
        if (price > 100000.0) {
            return ValidationResult(false, "Maksimum ücret 100.000 TL olabilir.")
        }
        return ValidationResult(true)
    }
}

object ParticipantCountValidator : ValidationRule<String> {
    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Kontenjan zorunludur.")
        }
        val count = trimmed.toIntOrNull()
            ?: return ValidationResult(false, "Sadece tam sayı giriniz.")
        if (count < 2 || count > 100) {
            return ValidationResult(false, "Kontenjan 2 ile 100 arasında olmalıdır.")
        }
        return ValidationResult(true)
    }
}

class MissingPlayerCountValidator(private val maxParticipants: Int) : ValidationRule<String> {
    override fun validate(value: String): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(true) // Optional
        }
        val count = trimmed.toIntOrNull()
            ?: return ValidationResult(false, "Sadece tam sayı giriniz.")
        if (count < 0 || count > 50) {
            return ValidationResult(false, "Eksik oyuncu sayısı 0 ile 50 arasında olmalıdır.")
        }
        if (count > maxParticipants) {
            return ValidationResult(false, "Eksik oyuncu sayısı toplam kontenjandan büyük olamaz.")
        }
        return ValidationResult(true)
    }
}

object DateTimeValidator {
    fun validateDates(startDateStr: String, endDateStr: String): ValidationResult {
        if (startDateStr.isEmpty()) {
            return ValidationResult(false, "Tarih/saat boş olamaz.")
        }
        val parsers = listOf(
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        )
        fun parseDate(value: String): Date? = parsers.firstNotNullOfOrNull { parser ->
            runCatching {
                parser.isLenient = false
                parser.parse(value)
            }.getOrNull()
        }

        return try {
            val start = parseDate(startDateStr) ?: return ValidationResult(false, "Geçersiz başlangıç tarihi formatı.")
            val now = Calendar.getInstance().time
            
            // Allow 5 minutes lag for user processing time
            val bufferNow = Date(now.time - 300_000)
            if (start.before(bufferNow)) {
                return ValidationResult(false, "Geçmiş zamanlı etkinlik oluşturulamaz.")
            }
            
            if (endDateStr.isNotEmpty()) {
                val end = parseDate(endDateStr) ?: return ValidationResult(false, "Geçersiz bitiş tarihi formatı.")
                if (end.before(start) || end == start) {
                    return ValidationResult(false, "Bitiş zamanı başlangıç zamanından sonra olmalıdır.")
                }
            }
            ValidationResult(true)
        } catch (e: Exception) {
            ValidationResult(false, "Tarih okunamadı. Örnek format: DD.MM.YYYY SS:DD")
        }
    }
}

object LocationValidator {
    fun validate(city: String, district: String, locationName: String): ValidationResult {
        if (city.trim().isEmpty()) {
            return ValidationResult(false, "Şehir alanı boş olamaz.")
        }
        if (district.trim().isEmpty()) {
            return ValidationResult(false, "İlçe alanı boş olamaz.")
        }
        if (locationName.trim().isEmpty()) {
            return ValidationResult(false, "Mekan / Konum ismi boş olamaz.")
        }
        if (locationName.trim().length > 120) {
            return ValidationResult(false, "Konum ismi en fazla 120 karakter olabilir.")
        }
        return ValidationResult(true)
    }
}

object VenueSlotValidator {
    fun validate(slot: VenueSlot): ValidationResult {
        if (slot.startTime.isEmpty() || slot.endTime.isEmpty()) {
            return ValidationResult(false, "Slot başlangıç/bitiş saati boş olamaz.")
        }
        return ValidationResult(true)
    }
}

object ReservationValidator {
    fun validate(venue: Venue?, selectedSlot: VenueSlot?, isUserLoggedIn: Boolean): ValidationResult {
        if (!isUserLoggedIn) {
            return ValidationResult(false, "Giriş yapmadan rezervasyon yapılamaz. Lütfen oturum açın.")
        }
        if (venue == null) {
            return ValidationResult(false, "Saha bilgisi bulunamadı.")
        }
        if (selectedSlot == null) {
            return ValidationResult(false, "Rezervasyon için uygun bir saat dilimi seçilmelidir.")
        }
        return ValidationResult(true)
    }
}
