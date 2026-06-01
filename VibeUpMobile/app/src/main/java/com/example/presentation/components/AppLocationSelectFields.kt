package com.example.presentation.components

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.location.TurkeyLocations

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppProvinceDistrictSelectRow(
    province: String,
    onProvinceChange: (String) -> Unit,
    district: String,
    onDistrictChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    provinceLabel: String = "İl",
    districtLabel: String = "İlçe",
    districtOptional: Boolean = false,
    provinceError: String? = null,
    enabled: Boolean = true,
    useFilledStyle: Boolean = false
) {
    val districtOptions = remember(province) { TurkeyLocations.districtsFor(province) }
    val districtEnabled = enabled && province.isNotBlank()
    val districtLabelText = if (districtOptional && districtLabel == "İlçe") {
        "$districtLabel (opsiyonel)"
    } else {
        districtLabel
    }

    AppAdaptiveFieldRow(
        modifier = modifier,
        first = {
            AppLocationDropdownField(
                value = province,
                options = TurkeyLocations.provinces,
                onValueChange = { selected ->
                    val (resolvedProvince, resolvedDistrict) = TurkeyLocations.onProvinceSelected(selected, district)
                    onProvinceChange(resolvedProvince)
                    if (resolvedDistrict != district) {
                        onDistrictChange(resolvedDistrict)
                    }
                },
                label = provinceLabel,
                placeholder = "İl seçin",
                leadingIcon = Icons.Default.LocationCity,
                errorText = provinceError,
                enabled = enabled,
                useFilledStyle = useFilledStyle
            )
        },
        second = {
            AppLocationDropdownField(
                value = district,
                options = districtOptions,
                onValueChange = onDistrictChange,
                label = districtLabelText,
                placeholder = if (province.isBlank()) "Önce il seçin" else "İlçe seçin",
                leadingIcon = Icons.Default.Place,
                enabled = districtEnabled,
                useFilledStyle = useFilledStyle
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppLocationDropdownField(
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "Seçin",
    leadingIcon: ImageVector? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    useFilledStyle: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    val displayValue = value.ifBlank { "" }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = {
                if (displayValue.isBlank()) {
                    Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            leadingIcon = leadingIcon?.let {
                {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = if (errorText != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = errorText != null,
            supportingText = errorText?.let {
                { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .menuAnchor(),
            shape = RoundedCornerShape(8.dp),
            colors = if (useFilledStyle) {
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
            } else {
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
            }
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
