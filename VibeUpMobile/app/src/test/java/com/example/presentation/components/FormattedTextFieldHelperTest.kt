package com.example.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattedTextFieldHelperTest {
    @Test
    fun birthDate_keepsCursorWhileTypingSeparators() {
        val result = FormattedTextFieldHelper.applyFormatChange(
            proposed = TextFieldValue("1995-06", TextRange(7)),
            formatter = com.example.domain.validation.BirthDateInputFormatter::format
        )

        assertEquals("1995-06", result.text)
        assertEquals(7, result.selection.end)
    }

    @Test
    fun birthDate_insertsHyphenWithoutJumpingToStart() {
        val result = FormattedTextFieldHelper.applyFormatChange(
            proposed = TextFieldValue("19956", TextRange(5)),
            formatter = com.example.domain.validation.BirthDateInputFormatter::format
        )

        assertEquals("1995-6", result.text)
        assertEquals(6, result.selection.end)
    }

    @Test
    fun phone_keepsCursorAfterSpaceInsertion() {
        val result = FormattedTextFieldHelper.applyFormatChange(
            proposed = TextFieldValue("5434", TextRange(4)),
            formatter = com.example.domain.validation.PhoneInputFormatter::format,
            significantChar = { it.isDigit() || it == '+' }
        )

        assertEquals("543 4", result.text)
        assertEquals(5, result.selection.end)
    }

    @Test
    fun username_filtersInvalidCharsWithoutResettingCursor() {
        val result = FormattedTextFieldHelper.applyFormatChange(
            proposed = TextFieldValue("abc!d", TextRange(5)),
            formatter = com.example.domain.validation.UsernameInputFormatter::format,
            significantChar = com.example.domain.validation.UsernameInputFormatter::isSignificant
        )

        assertEquals("abcd", result.text)
        assertEquals(4, result.selection.end)
    }
}
