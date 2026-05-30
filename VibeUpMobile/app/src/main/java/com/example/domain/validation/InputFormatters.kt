package com.example.domain.validation

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.min

object PhoneInputFormatter {
    fun format(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""

        val allowPlus = trimmed.startsWith('+')
        val digits = input.filter { it.isDigit() }
        if (digits.isEmpty()) return if (allowPlus) "+" else ""

        return when {
            allowPlus || (digits.startsWith("90") && digits.length > 10) -> {
                val national = if (digits.startsWith("90")) digits.drop(2).take(10) else digits.take(10)
                "+90 ${formatTenDigitNational(national)}".trimEnd()
            }

            digits.startsWith('0') -> formatWithLeadingZero(digits.take(11))

            else -> formatTenDigitNational(digits.take(10))
        }
    }

    private fun formatTenDigitNational(digits: String): String = when (digits.length) {
        0 -> ""
        in 1..3 -> digits
        in 4..6 -> "${digits.take(3)} ${digits.drop(3)}"
        else -> "${digits.take(3)} ${digits.substring(3, min(6, digits.length))}${if (digits.length > 6) " ${digits.drop(6)}" else ""}"
    }

    private fun formatWithLeadingZero(digits: String): String = buildString {
        append(digits.take(min(4, digits.length)))
        if (digits.length > 4) {
            append(' ')
            append(digits.substring(4, min(7, digits.length)))
        }
        if (digits.length > 7) {
            append(' ')
            append(digits.substring(7, min(9, digits.length)))
        }
        if (digits.length > 9) {
            append(' ')
            append(digits.drop(9))
        }
    }
}

object EmailOrPhoneInputFormatter {
    fun format(input: String): String {
        if ('@' in input) return input
        return PhoneInputFormatter.format(input)
    }

    fun isSignificant(char: Char): Boolean = char.isDigit() || char == '+' || char == '@' || char.isLetter() || char == '.' || char == '_' || char == '-'
}

object BirthDateInputFormatter {
    private val isoRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun format(input: String): String {
        val digits = input.filter { it.isDigit() }
        if (digits.isEmpty()) return ""

        if (digits.length == 8 && !input.contains('-')) {
            parseCompactDigits(digits)?.let { return it }
        }

        val limited = digits.take(8)
        return when (limited.length) {
            in 0..4 -> limited
            in 5..6 -> "${limited.take(4)}-${limited.drop(4)}"
            else -> "${limited.take(4)}-${limited.substring(4, 6)}-${limited.drop(6)}"
        }
    }

    fun parseIsoToMillis(iso: String): Long? {
        if (!isoRegex.matches(iso)) return null
        return runCatching {
            val parts = iso.split('-')
            val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            calendar.clear()
            calendar.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            calendar.timeInMillis
        }.getOrNull()
    }

    fun millisToIso(millis: Long): String {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = millis
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun parseCompactDigits(digits: String): String? {
        val dayFirst = digits.substring(0, 2).toIntOrNull() ?: return null
        val monthFirst = digits.substring(2, 4).toIntOrNull() ?: return null
        val yearFirst = digits.substring(4, 8).toIntOrNull() ?: return null
        if (dayFirst in 1..31 && monthFirst in 1..12 && yearFirst in 1900..2100) {
            return String.format(Locale.US, "%04d-%02d-%02d", yearFirst, monthFirst, dayFirst)
        }

        val yearLeading = digits.substring(0, 4).toIntOrNull() ?: return null
        val monthLeading = digits.substring(4, 6).toIntOrNull() ?: return null
        val dayLeading = digits.substring(6, 8).toIntOrNull() ?: return null
        if (yearLeading in 1900..2100 && monthLeading in 1..12 && dayLeading in 1..31) {
            return String.format(Locale.US, "%04d-%02d-%02d", yearLeading, monthLeading, dayLeading)
        }
        return null
    }
}

object BirthDateValidator : ValidationRule<String> {
    private val isoRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    override fun validate(value: String): ValidationResult {
        val normalized = BirthDateInputFormatter.format(value)
        if (!isoRegex.matches(normalized)) {
            return ValidationResult(false, "Doğum tarihi YYYY-AA-GG formatında olmalı.")
        }

        val millis = BirthDateInputFormatter.parseIsoToMillis(normalized)
            ?: return ValidationResult(false, "Geçerli bir doğum tarihi girin.")

        val birth = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
        val today = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        if (birth.after(today)) {
            return ValidationResult(false, "Doğum tarihi gelecekte olamaz.")
        }

        val minAgeCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            add(Calendar.YEAR, -13)
        }
        if (birth.after(minAgeCalendar)) {
            return ValidationResult(false, "Kayıt için en az 13 yaşında olmalısınız.")
        }

        return ValidationResult(true)
    }
}

object EventDateInputFormatter {
    fun format(input: String): String {
        val digits = input.filter { it.isDigit() }
        if (digits.isEmpty()) return ""

        if (digits.length == 8 && !input.contains('.')) {
            parseCompactDigits(digits)?.let { return it }
        }

        val limited = digits.take(8)
        return when (limited.length) {
            in 0..2 -> limited
            in 3..4 -> "${limited.take(2)}.${limited.drop(2)}"
            else -> "${limited.take(2)}.${limited.substring(2, 4)}.${limited.drop(4)}"
        }
    }

    fun parseToMillis(value: String): Long? {
        val digits = value.filter { it.isDigit() }
        if (digits.length != 8) return null
        val day = digits.substring(0, 2).toIntOrNull() ?: return null
        val month = digits.substring(2, 4).toIntOrNull() ?: return null
        val year = digits.substring(4, 8).toIntOrNull() ?: return null
        return runCatching {
            val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            calendar.clear()
            calendar.set(year, month - 1, day)
            calendar.timeInMillis
        }.getOrNull()
    }

    fun millisToDisplay(millis: Long): String {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = millis
        return String.format(
            Locale.US,
            "%02d.%02d.%04d",
            calendar.get(Calendar.DAY_OF_MONTH),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.YEAR)
        )
    }

    private fun parseCompactDigits(digits: String): String? {
        val day = digits.substring(0, 2).toIntOrNull() ?: return null
        val month = digits.substring(2, 4).toIntOrNull() ?: return null
        val year = digits.substring(4, 8).toIntOrNull() ?: return null
        if (day in 1..31 && month in 1..12 && year in 1900..2100) {
            return String.format(Locale.US, "%02d.%02d.%04d", day, month, year)
        }
        return null
    }
}

object TimeInputFormatter {
    fun format(input: String): String {
        val digits = input.filter { it.isDigit() }.take(4)
        return when (digits.length) {
            in 0..2 -> digits
            else -> "${digits.take(2)}:${digits.drop(2)}"
        }
    }
}

object PriceInputFormatter {
    fun format(input: String): String {
        val cleaned = buildString {
            var decimalUsed = false
            input.forEach { char ->
                when {
                    char.isDigit() -> append(char)
                    (char == '.' || char == ',') && !decimalUsed -> {
                        append(',')
                        decimalUsed = true
                    }
                }
            }
        }

        val parts = cleaned.split(',')
        val integerPart = parts.firstOrNull().orEmpty().take(6)
        val decimalPart = parts.getOrNull(1)?.take(2).orEmpty()
        val groupedInteger = integerPart
            .reversed()
            .chunked(3)
            .joinToString(".")
            .reversed()

        return when {
            cleaned.contains(',') && decimalPart.isNotEmpty() -> "$groupedInteger,$decimalPart"
            cleaned.contains(',') -> "$groupedInteger,"
            groupedInteger.isNotEmpty() -> groupedInteger
            else -> ""
        }
    }

    fun parseToDouble(value: String): Double? {
        val normalized = value.replace(".", "").replace(',', '.')
        return normalized.toDoubleOrNull()
    }
}

object IntegerInputFormatter {
    fun format(input: String, maxDigits: Int = 6): String = input.filter { it.isDigit() }.take(maxDigits)
}

object UsernameInputFormatter {
    fun format(input: String): String =
        input.lowercase().filter { it.isLetterOrDigit() || it == '.' || it == '_' }.take(20)

    fun isSignificant(char: Char): Boolean = char.isLetterOrDigit() || char == '.' || char == '_'
}

object OtpInputFormatter {
    fun format(input: String): String = IntegerInputFormatter.format(input, maxDigits = 6)
}
