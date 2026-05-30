package com.example.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

object FormattedTextFieldHelper {
    fun applyFormatChange(
        proposed: TextFieldValue,
        formatter: (String) -> String,
        significantChar: (Char) -> Boolean = { it.isDigit() },
        maxLength: Int? = null
    ): TextFieldValue {
        val formatted = formatter(proposed.text)
        val coerced = if (maxLength != null && formatted.length > maxLength) {
            formatted.take(maxLength)
        } else {
            formatted
        }

        if (coerced == proposed.text) {
            val safeSelection = clampSelection(proposed.selection, coerced.length)
            return proposed.copy(selection = safeSelection)
        }

        val selection = calculateSelection(
            source = proposed.text,
            cursor = proposed.selection.end,
            formatted = coerced,
            significantChar = significantChar
        )
        return TextFieldValue(coerced, selection)
    }

    fun calculateSelection(
        source: String,
        cursor: Int,
        formatted: String,
        significantChar: (Char) -> Boolean
    ): TextRange {
        val safeCursor = cursor.coerceIn(0, source.length)
        val significantBefore = source.substring(0, safeCursor).count(significantChar)
        if (significantBefore == 0) {
            return TextRange(0)
        }

        var count = 0
        var newCursor = 0
        for (index in formatted.indices) {
            if (significantChar(formatted[index])) {
                count++
            }
            newCursor = index + 1
            if (count >= significantBefore) {
                break
            }
        }

        return TextRange(newCursor.coerceIn(0, formatted.length))
    }

    private fun clampSelection(selection: TextRange, textLength: Int): TextRange {
        val start = selection.start.coerceIn(0, textLength)
        val end = selection.end.coerceIn(0, textLength)
        return TextRange(start, end)
    }
}
