package com.example.presentation.screens.motor_ride

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.JoinMotorRideRequest
import com.example.domain.model.MotorRideDetail
import com.example.presentation.components.AppIntegerField
import com.example.presentation.components.AppPrimaryButton
import com.example.presentation.components.AppTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotorRideJoinSheet(
    detail: MotorRideDetail,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (JoinMotorRideRequest) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var engineCc by remember { mutableStateOf("") }
    var bikeType by remember { mutableStateOf(detail.allowedBikeTypes.firstOrNull().orEmpty()) }
    var pillionCount by remember { mutableIntStateOf(0) }
    var pillionNames by remember { mutableStateOf("") }
    var experienceYears by remember { mutableStateOf("0") }
    var hasIntercom by remember { mutableStateOf(false) }
    var emergencyContact by remember { mutableStateOf("") }
    var gearConfirmed by remember { mutableStateOf(false) }
    var briefingAcknowledged by remember { mutableStateOf(!detail.safetyBriefingRequired) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val bikeTypeOptions = detail.allowedBikeTypes.ifEmpty {
        listOf("Naked", "Sport", "Touring", "Adventure", "Cruiser", "Scooter", "Enduro")
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Motor Profili", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Sürüşe katılmadan önce motosiklet bilgilerini paylaş.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AppTextField(value = brand, onValueChange = { brand = it }, label = "Marka", placeholder = "Honda")
            AppTextField(value = model, onValueChange = { model = it }, label = "Model", placeholder = "CB650R")
            AppIntegerField(value = engineCc, onValueChange = { engineCc = it }, label = "Motor Hacmi (cc)", maxDigits = 4)

            Text("Motosiklet Tipi", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                bikeTypeOptions.take(4).forEach { option ->
                    FilterChip(
                        selected = bikeType == option,
                        onClick = { bikeType = option },
                        label = { Text(option) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                bikeTypeOptions.drop(4).forEach { option ->
                    FilterChip(
                        selected = bikeType == option,
                        onClick = { bikeType = option },
                        label = { Text(option) }
                    )
                }
            }

            AppIntegerField(
                value = pillionCount.toString(),
                onValueChange = { pillionCount = it.toIntOrNull()?.coerceAtMost(detail.maxPillionPerBike) ?: 0 },
                label = "Yolcu Sayısı (max ${detail.maxPillionPerBike})",
                maxDigits = 1
            )
            if (pillionCount > 0) {
                AppTextField(value = pillionNames, onValueChange = { pillionNames = it }, label = "Yolcu İsimleri")
            }
            AppIntegerField(value = experienceYears, onValueChange = { experienceYears = it }, label = "Deneyim (yıl)", maxDigits = 2)
            AppTextField(value = emergencyContact, onValueChange = { emergencyContact = it }, label = "Acil İletişim (opsiyonel)")

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = hasIntercom, onCheckedChange = { hasIntercom = it })
                Text("Kask interkomum var")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = gearConfirmed, onCheckedChange = { gearConfirmed = it })
                Text("Koruyucu ekipmanımı onaylıyorum")
            }
            if (detail.safetyBriefingRequired) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = briefingAcknowledged, onCheckedChange = { briefingAcknowledged = it })
                    Text("Güvenlik brifingini okudum")
                }
            }

            detail.minEngineCc?.let { min ->
                detail.maxEngineCc?.let { max ->
                    Text("İzin verilen CC: $min – $max", style = MaterialTheme.typography.bodySmall)
                }
            }

            errorText?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(8.dp))
            AppPrimaryButton(
                text = if (isSubmitting) "Kaydediliyor..." else "Profili Kaydet",
                enabled = !isSubmitting,
                onClick = {
                    val cc = engineCc.toIntOrNull()
                    when {
                        brand.isBlank() || model.isBlank() -> errorText = "Marka ve model zorunlu."
                        cc == null -> errorText = "Geçerli bir CC girin."
                        bikeType.isBlank() -> errorText = "Motosiklet tipi seçin."
                        !gearConfirmed -> errorText = "Ekipman onayı zorunlu."
                        detail.safetyBriefingRequired && !briefingAcknowledged -> errorText = "Brifing onayı zorunlu."
                        detail.minEngineCc != null && cc < detail.minEngineCc -> errorText = "Minimum ${detail.minEngineCc} cc gerekli."
                        detail.maxEngineCc != null && cc > detail.maxEngineCc -> errorText = "Maksimum ${detail.maxEngineCc} cc."
                        else -> {
                            errorText = null
                            onSubmit(
                                JoinMotorRideRequest(
                                    motorcycleBrand = brand.trim(),
                                    motorcycleModel = model.trim(),
                                    engineCc = cc,
                                    bikeType = bikeType,
                                    pillionCount = pillionCount,
                                    pillionNames = pillionNames.ifBlank { null },
                                    experienceYears = experienceYears.toIntOrNull() ?: 0,
                                    hasIntercom = hasIntercom,
                                    emergencyContact = emergencyContact.ifBlank { null },
                                    gearConfirmed = gearConfirmed,
                                    briefingAcknowledged = briefingAcknowledged
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
