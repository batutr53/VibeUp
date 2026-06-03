package com.example.presentation.screens.reservation

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ReservationDetail
import com.example.presentation.components.LoadingState
import com.example.presentation.viewmodel.AppViewModel
import com.example.presentation.viewmodel.ReservationDetailUiState
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservationDetailScreen(viewModel: AppViewModel, reservationId: String, onBackClick: () -> Unit) {
    val state by viewModel.reservationDetailState.collectAsState()
    LaunchedEffect(reservationId) { viewModel.loadReservationDetail(reservationId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rezervasyon Detayı", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        when (val current = state) {
            ReservationDetailUiState.Loading -> LoadingState(message = "Rezervasyon yükleniyor...")
            is ReservationDetailUiState.Error -> Column(
                Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(current.message, color = MaterialTheme.colorScheme.error)
                Button(onClick = { viewModel.loadReservationDetail(reservationId) }) { Text("Tekrar dene") }
            }
            is ReservationDetailUiState.Success -> ReservationDetailContent(
                detail = current.detail,
                onCustomerCancel = { viewModel.cancelReservationFromDetail(reservationId) },
                onOwnerAction = { action, amount -> viewModel.runOwnerReservationAction(reservationId, action, amount) },
                onCheckIn = { entryCode -> viewModel.checkInReservation(reservationId, entryCode) },
                onReview = { rating, comment -> viewModel.reviewCompletedReservation(reservationId, current.detail.reservation.venueId, rating, comment) },
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun ReservationDetailContent(
    detail: ReservationDetail,
    onCustomerCancel: () -> Unit,
    onOwnerAction: (String, Double?) -> Unit,
    onCheckIn: (String) -> Unit,
    onReview: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reservation = detail.reservation
    val context = LocalContext.current
    var refundAmount by remember { mutableStateOf("") }
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var entryCode by remember { mutableStateOf("") }
    var reviewComment by remember { mutableStateOf("") }
    var reviewRating by remember { mutableStateOf(5) }
    val parsedRefundAmount = refundAmount.toDoubleOrNull()
    val refundError = refundAmount.isNotBlank() && (parsedRefundAmount == null || parsedRefundAmount <= 0.0)
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DetailCard("Rezervasyon Özeti") {
            DetailRow("Mekan", reservation.venueName)
            DetailRow("Tarih", reservation.date)
            DetailRow("Saat", "${reservation.startTime} - ${reservation.endTime}")
            DetailRow("Durum", reservation.status)
            DetailRow("Ödeme", reservation.paymentStatus)
        }
        DetailCard("Ücretler") {
            DetailRow("Toplam", "${reservation.totalAmount} TL")
            DetailRow("Kapora", "${reservation.depositAmount} TL")
            DetailRow("Kalan", "${detail.remainingAmount} TL")
        }
        DetailCard("İptal Politikası") {
            Text(
                if (detail.canCancel) {
                    "Rezervasyon iptal edilebilir. Kesin iade tutarı ödeme hareketlerine ve mekan işlemlerine göre kayda geçirilir."
                } else {
                    "Bu rezervasyonun mevcut durumunda iptal işlemi kapalıdır. Destek gerektiğinde işlem geçmişini referans olarak kullanın."
                }
            )
        }
        DetailCard("Ödeme Makbuzu") {
            if (detail.payments.isEmpty()) Text("Henüz ödeme hareketi yok.")
            detail.payments.forEach { DetailRow("${it.provider} - ${it.status}", "${it.amount} TL\n${it.createdAt}") }
        }
        reservation.entryCode?.let { code ->
            DetailCard("Saha Giris Kodu") {
                DetailRow("Kod", code)
                Text(reservation.checkedInAt?.let { "Giris dogrulandi: $it" } ?: "Bu kodu sahaya girerken isletmeye gosterin.")
            }
        }
        OutlinedButton(
            onClick = {
                val start = LocalDate.parse(reservation.date).atTime(LocalTime.parse(reservation.startTime.take(5)))
                val end = LocalDate.parse(reservation.date).atTime(LocalTime.parse(reservation.endTime.take(5)))
                val zone = ZoneId.systemDefault()
                context.startActivity(
                    Intent(Intent.ACTION_INSERT)
                        .setData(CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.Events.TITLE, "${reservation.venueName} rezervasyonu")
                        .putExtra(CalendarContract.Events.DESCRIPTION, "VibeUp rezervasyon kodu: ${reservation.id}")
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.atZone(zone).toInstant().toEpochMilli())
                        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.atZone(zone).toInstant().toEpochMilli())
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Takvime ekle ve hatırlatıcı kur") }
        DetailCard("İşlem Geçmişi") {
            if (detail.history.isEmpty()) Text("Henüz işlem geçmişi yok.")
            detail.history.forEach { DetailRow(it.operationType, "${it.note}\n${it.createdAt}") }
        }
        if (detail.isCustomer && detail.canCancel) {
            OutlinedButton(onClick = { pendingAction = "customerCancel" }, modifier = Modifier.fillMaxWidth()) { Text("Rezervasyonu iptal et") }
        }
        if (detail.isVenueOwner) {
            if (detail.canCheckIn) {
                OutlinedTextField(
                    value = entryCode,
                    onValueChange = { entryCode = it.uppercase().take(12) },
                    label = { Text("Musteri giris kodu") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { onCheckIn(entryCode) }, enabled = entryCode.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text("Saha girisini dogrula")
                }
            }
            if (detail.canCollectRemainingPayment) Button(onClick = { pendingAction = "collect" }, Modifier.fillMaxWidth()) { Text("Kalan ödemeyi tahsil et") }
            if (detail.canComplete) Button(onClick = { pendingAction = "complete" }, Modifier.fillMaxWidth()) { Text("Rezervasyonu tamamla") }
            if (detail.canMarkNoShow) OutlinedButton(onClick = { pendingAction = "noshow" }, Modifier.fillMaxWidth()) { Text("Gelmedi olarak işaretle") }
            if (detail.canCancel) OutlinedButton(onClick = { pendingAction = "cancel" }, Modifier.fillMaxWidth()) { Text("Mekan sahibi olarak iptal et") }
            if (detail.canManualRefund) {
                OutlinedTextField(
                    refundAmount,
                    { refundAmount = it },
                    label = { Text("İade tutarı") },
                    isError = refundError,
                    supportingText = { if (refundError) Text("Sıfırdan büyük geçerli bir tutar girin.") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { if (!refundError && parsedRefundAmount != null) pendingAction = "refund" },
                    enabled = parsedRefundAmount != null && parsedRefundAmount > 0.0,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Manuel iade kaydet") }
            }
        }
        if (detail.canReview) {
            DetailCard("Sahayi Degerlendir") {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { rating ->
                        OutlinedButton(onClick = { reviewRating = rating }) {
                            Text(if (rating == reviewRating) "★$rating" else rating.toString())
                        }
                    }
                }
                OutlinedTextField(
                    value = reviewComment,
                    onValueChange = { reviewComment = it.take(1000) },
                    label = { Text("Yorumunuz") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { onReview(reviewRating, reviewComment) }, enabled = reviewComment.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text("Degerlendirmeyi gonder")
                }
            }
        }
    }
    pendingAction?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text("İşlemi onaylayın") },
            text = { Text("Bu işlem rezervasyon kaydını güncelleyecek. Devam etmek istiyor musunuz?") },
            dismissButton = { OutlinedButton(onClick = { pendingAction = null }) { Text("Vazgeç") } },
            confirmButton = {
                Button(onClick = {
                    pendingAction = null
                    if (action == "customerCancel") onCustomerCancel()
                    else onOwnerAction(action, if (action == "refund") parsedRefundAmount else null)
                }) { Text("Onayla") }
            }
        )
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
    }
}
