package com.example.presentation.screens.foot_activity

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.FootActivityDetail
import com.example.domain.model.JoinFootActivityRequest
import com.example.presentation.components.AppPrimaryButton
import com.example.presentation.components.AppTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootActivityJoinSheet(
    detail: FootActivityDetail,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (JoinFootActivityRequest) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fitnessLevel by remember { mutableStateOf("Intermediate") }
    var preferredPace by remember { mutableStateOf(detail.paceLevel.ifBlank { "Moderate" }) }
    var emergencyContact by remember { mutableStateOf("") }
    var medicalNotes by remember { mutableStateOf("") }
    var gearConfirmed by remember { mutableStateOf(false) }
    var briefingAcknowledged by remember { mutableStateOf(!detail.safetyBriefingRequired) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val fitnessOptions = listOf("Beginner", "Intermediate", "Advanced")
    val paceOptions = listOf("Easy", "Moderate", "Fast")

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Katılım Profili", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Etkinliğe katılmadan önce fitness seviyeni ve tempo tercihini paylaş.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Fitness Seviyesi", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                fitnessOptions.forEach { option ->
                    FilterChip(
                        selected = fitnessLevel == option,
                        onClick = { fitnessLevel = option },
                        label = { Text(option) }
                    )
                }
            }

            Text("Tercih Edilen Tempo", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                paceOptions.forEach { option ->
                    FilterChip(
                        selected = preferredPace == option,
                        onClick = { preferredPace = option },
                        label = { Text(option) }
                    )
                }
            }

            AppTextField(value = emergencyContact, onValueChange = { emergencyContact = it }, label = "Acil İletişim (opsiyonel)")
            AppTextField(value = medicalNotes, onValueChange = { medicalNotes = it }, label = "Sağlık Notu (opsiyonel)")

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = gearConfirmed, onCheckedChange = { gearConfirmed = it })
                Text("Uygun ayakkabı/ekipmanım var")
            }
            if (detail.safetyBriefingRequired) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = briefingAcknowledged, onCheckedChange = { briefingAcknowledged = it })
                    Text("Güvenlik brifingini okudum")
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
                    when {
                        !gearConfirmed -> errorText = "Ekipman onayı zorunlu."
                        detail.safetyBriefingRequired && !briefingAcknowledged -> errorText = "Brifing onayı zorunlu."
                        else -> {
                            errorText = null
                            onSubmit(
                                JoinFootActivityRequest(
                                    fitnessLevel = fitnessLevel,
                                    preferredPace = preferredPace,
                                    emergencyContact = emergencyContact.ifBlank { null },
                                    medicalNotes = medicalNotes.ifBlank { null },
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
