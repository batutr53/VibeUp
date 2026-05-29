package com.example.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.validation.BirthDateInputFormatter
import com.example.domain.validation.EmailOrPhoneInputFormatter
import com.example.domain.validation.EventDateInputFormatter
import com.example.domain.validation.IntegerInputFormatter
import com.example.domain.validation.PhoneInputFormatter
import com.example.domain.validation.PriceInputFormatter
import com.example.domain.validation.TimeInputFormatter
import com.example.ui.theme.isCompactWidth
import java.util.Calendar
import java.util.TimeZone

@Composable
fun AppPhoneField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "543 409 9475",
    errorText: String? = null
) {
    AppTextField(
        value = value,
        onValueChange = { onValueChange(PhoneInputFormatter.format(it)) },
        label = label,
        placeholder = placeholder,
        errorText = errorText,
        leadingIcon = Icons.Default.Phone,
        keyboardType = KeyboardType.Phone,
        modifier = modifier
    )
}

@Composable
fun AppEmailOrPhoneField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "ornek@mail.com veya 543 409 9475",
    errorText: String? = null,
    leadingIcon: ImageVector? = null
) {
    AppTextField(
        value = value,
        onValueChange = { onValueChange(EmailOrPhoneInputFormatter.format(it)) },
        label = label,
        placeholder = placeholder,
        errorText = errorText,
        leadingIcon = leadingIcon,
        keyboardType = if (value.contains('@')) KeyboardType.Email else KeyboardType.Phone,
        maxLength = 100,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBirthDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "1995-06-30",
    errorText: String? = null,
    leadingIcon: ImageVector? = Icons.Default.CalendarMonth,
    minAgeYears: Int = 13
) {
    var showPicker by remember { mutableStateOf(false) }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val initialMillis = remember(value) { BirthDateInputFormatter.parseIsoToMillis(BirthDateInputFormatter.format(value)) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        yearRange = IntRange(1920, currentYear - minAgeYears)
    )

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onValueChange(BirthDateInputFormatter.millisToIso(millis))
                    }
                    showPicker = false
                }) { Text("Seç") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("İptal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AppTextField(
        value = value,
        onValueChange = { onValueChange(BirthDateInputFormatter.format(it)) },
        label = label,
        placeholder = placeholder,
        errorText = errorText,
        leadingIcon = leadingIcon,
        keyboardType = KeyboardType.Number,
        modifier = modifier,
        trailingIcon = Icons.Default.CalendarMonth,
        onTrailingIconClick = { showPicker = true },
        supportingText = if (isCompactWidth()) "Takvim veya elle: 30061995" else "Elle yazabilir veya takvimden seçebilirsiniz."
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppEventDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "30.06.1995",
    errorText: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }
    val todayMillis = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val initialMillis = remember(value) { EventDateInputFormatter.parseToMillis(value) ?: todayMillis }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        yearRange = IntRange(Calendar.getInstance().get(Calendar.YEAR), Calendar.getInstance().get(Calendar.YEAR) + 2)
    )

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onValueChange(EventDateInputFormatter.millisToDisplay(millis))
                    }
                    showPicker = false
                }) { Text("Seç") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("İptal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AppTextField(
        value = value,
        onValueChange = { onValueChange(EventDateInputFormatter.format(it)) },
        label = label,
        placeholder = placeholder,
        errorText = errorText,
        leadingIcon = Icons.Default.DateRange,
        keyboardType = KeyboardType.Number,
        modifier = modifier,
        trailingIcon = Icons.Default.CalendarMonth,
        onTrailingIconClick = { showPicker = true },
        supportingText = if (isCompactWidth()) "GG.AA.YYYY" else "GG.AA.YYYY — 30061995 yazınca otomatik biçimlenir."
    )
}

@Composable
fun AppTimeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "20:00",
    errorText: String? = null
) {
    AppTextField(
        value = value,
        onValueChange = { onValueChange(TimeInputFormatter.format(it)) },
        label = label,
        placeholder = placeholder,
        errorText = errorText,
        leadingIcon = Icons.Default.Schedule,
        keyboardType = KeyboardType.Number,
        modifier = modifier,
        supportingText = if (isCompactWidth()) null else "SS:DD — 2000 yazınca 20:00 olur."
    )
}

@Composable
fun AppPriceField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "100",
    errorText: String? = null
) {
    AppTextField(
        value = value,
        onValueChange = { onValueChange(PriceInputFormatter.format(it)) },
        label = label,
        placeholder = placeholder,
        errorText = errorText,
        keyboardType = KeyboardType.Decimal,
        modifier = modifier,
        supportingText = "Ücretsiz bırakmak için boş bırakın."
    )
}

@Composable
fun AppIntegerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    maxDigits: Int = 6,
    leadingIcon: ImageVector? = null
) {
    AppTextField(
        value = value,
        onValueChange = { onValueChange(IntegerInputFormatter.format(it, maxDigits)) },
        label = label,
        placeholder = placeholder,
        errorText = errorText,
        leadingIcon = leadingIcon,
        keyboardType = KeyboardType.Number,
        modifier = modifier
    )
}
