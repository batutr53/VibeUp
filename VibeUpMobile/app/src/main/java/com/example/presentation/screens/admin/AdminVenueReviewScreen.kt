package com.example.presentation.screens.admin

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.vibeup.shared.AdminInboxPolicy
import com.aistudio.vibeup.shared.AdminVenueReviewScorer
import com.aistudio.vibeup.shared.SharedAdminInboxItem
import com.aistudio.vibeup.shared.SharedAdminVenueReview
import com.example.data.api.ApiConfig
import com.example.domain.model.Venue
import com.example.presentation.viewmodel.AppViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminVenueReviewScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onOpenVenue: (String) -> Unit
) {
    val context = LocalContext.current
    val venues by viewModel.adminVenueReviews.collectAsState()
    val feedback by viewModel.profileFeedback.collectAsState()
    val (selectedStatus, setSelectedStatus) = remember { mutableStateOf("PendingReview") }
    val (rejectVenue, setRejectVenue) = remember { mutableStateOf<Venue?>(null) }
    val (rejectReason, setRejectReason) = remember { mutableStateOf("") }
    val inboxItems = remember(venues) { AdminInboxPolicy.sort(venues.map { it.toAdminInboxItem() }) }
    val venuesById = remember(venues) { venues.associateBy { it.id } }

    LaunchedEffect(selectedStatus) {
        viewModel.loadAdminVenueReviews(selectedStatus)
    }

    LaunchedEffect(feedback) {
        if (!feedback.isNullOrBlank()) {
            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
            viewModel.clearProfileFeedback()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Saha Onay Merkezi", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PendingReview" to "Bekleyen", "Rejected" to "Reddedilen", "Approved" to "Onaylı").forEach { (status, label) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selectedStatus == status) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        TextButton(onClick = { setSelectedStatus(status) }) {
                            Text(label, color = if (selectedStatus == status) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            AdminReviewInboxSummary(venues = venues)

            if (venues.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                    Text("Bu filtrede incelenecek saha yok.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                }
            } else {
                inboxItems.forEach { item ->
                    val venue = venuesById[item.venueId] ?: return@forEach
                    AdminVenueReviewCard(
                        venue = venue,
                        inboxItem = item,
                        onOpenVenue = { onOpenVenue(venue.id) },
                        onOpenProof = {
                            viewModel.downloadVenueOwnershipProof(venue.id) { result ->
                                result.fold(
                                    onSuccess = { bytes -> openOwnershipProof(context, venue.id, bytes) },
                                    onFailure = {
                                        Toast.makeText(context, it.message ?: "Kanıt dosyası açılamadı.", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        },
                        onApprove = { viewModel.approveVenueReview(venue.id, selectedStatus) },
                        onReject = {
                            setRejectVenue(venue)
                            setRejectReason("")
                        }
                    )
                }
            }
        }
    }

    rejectVenue?.let { venue ->
        AlertDialog(
            onDismissRequest = { setRejectVenue(null) },
            title = { Text("Sahayı reddet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(venue.name)
                    val quickReasons = listOf(
                        "Kanit okunmuyor",
                        "Adres ve konum uyusmuyor",
                        "Belge yetkiyi kanitlamiyor",
                        "Belge tarihi gecersiz"
                    )
                    quickReasons.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { reason ->
                                OutlinedButton(
                                    onClick = { setRejectReason(reason) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(reason, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (row.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = setRejectReason,
                        label = { Text("Red nedeni") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (rejectReason.length < 5) {
                            Toast.makeText(context, "Red nedeni yazın.", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        viewModel.rejectVenueReview(venue.id, rejectReason, selectedStatus)
                        setRejectVenue(null)
                    }
                ) { Text("Reddet") }
            },
            dismissButton = {
                TextButton(onClick = { setRejectVenue(null) }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun AdminReviewInboxSummary(venues: List<Venue>) {
    val readyCount = venues.count { it.hasOwnershipProof }
    val missingProofCount = venues.count { !it.hasOwnershipProof }
    val averageScore = venues.takeIf { it.isNotEmpty() }?.map { adminReviewScore(it) }?.average()?.toInt() ?: 0

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Admin Onay Inbox'i", fontWeight = FontWeight.ExtraBold)
                    Text("Basvurular kanit, adres ve skor sinyalleriyle siralanmaya hazir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminInboxMetric("Toplam", venues.size, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                AdminInboxMetric("Kanitli", readyCount, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                AdminInboxMetric("Eksik", missingProofCount, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                AdminInboxMetric("Skor", averageScore, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AdminInboxMetric(label: String, value: Int, tone: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(8.dp), color = tone.copy(alpha = 0.1f)) {
        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value.toString(), color = tone, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = tone)
        }
    }
}

private fun adminReviewScore(venue: Venue): Int {
    return AdminVenueReviewScorer.score(venue.toSharedAdminVenueReview())
}

private fun adminRiskLabel(venue: Venue): String =
    AdminVenueReviewScorer.riskLabel(venue.toSharedAdminVenueReview())

private fun Venue.toAdminInboxItem(): SharedAdminInboxItem =
    AdminInboxPolicy.item(
        venue = toSharedAdminVenueReview(),
        venueId = id,
        venueName = name
    )

private fun Venue.toSharedAdminVenueReview(): SharedAdminVenueReview = SharedAdminVenueReview(
    hasOwnershipProof = hasOwnershipProof,
    address = address,
    latitude = latitude,
    longitude = longitude,
    description = description,
    pricePerHour = pricePerHour,
    ownershipProofDocumentType = ownershipProofDocumentType,
    ownershipProofExpiresAt = ownershipProofExpiresAt
)

@Composable
private fun AdminVenueReviewCard(
    venue: Venue,
    inboxItem: SharedAdminInboxItem,
    onOpenVenue: () -> Unit,
    onOpenProof: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val reviewScore = inboxItem.score
    val scoreTone = when {
        reviewScore >= 80 -> MaterialTheme.colorScheme.primary
        reviewScore >= 60 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    val riskLabel = inboxItem.riskLabel
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(venue.name, fontWeight = FontWeight.ExtraBold)
                    Text("${venue.type} • ${venue.district}, ${venue.city}", style = MaterialTheme.typography.bodySmall)
                }
                Text("${venue.pricePerHour.toInt()} TL", fontWeight = FontWeight.Bold)
            }
            Text(venue.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Text(venue.description, style = MaterialTheme.typography.bodySmall)
            Surface(shape = RoundedCornerShape(8.dp), color = scoreTone.copy(alpha = 0.1f)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Inceleme skoru", fontWeight = FontWeight.Bold, color = scoreTone)
                        Text("$reviewScore/100", fontWeight = FontWeight.ExtraBold, color = scoreTone)
                    }
                    Text(riskLabel, style = MaterialTheme.typography.bodySmall, color = scoreTone)
                    Text(
                        "Sonraki aksiyon: ${inboxItem.nextAction}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scoreTone
                    )
                }
            }
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (venue.hasOwnershipProof) Icons.Default.Description else Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = if (venue.hasOwnershipProof) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Text(
                    if (venue.hasOwnershipProof) "Kanıt yüklendi: ${venue.ownershipProofUrl ?: "-"}" else "Kanıt yok",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }
            if (!venue.ownershipProofDocumentType.isNullOrBlank()) {
                Text(
                    "Belge türü: ${venue.ownershipProofDocumentType}${venue.ownershipProofExpiresAt?.let { " • Geçerlilik: $it" }.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedButton(
                onClick = onOpenProof,
                enabled = resolveOwnershipProofUrl(venue.ownershipProofUrl) != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Description, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                Text("Kanıtı Aç")
            }
            venue.verificationNote?.let {
                Text("Son not: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenVenue, modifier = Modifier.weight(1f)) {
                    Text("Detay")
                }
                OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f)) {
                    Text("Reddet")
                }
                Button(onClick = onApprove, modifier = Modifier.weight(1f), enabled = venue.hasOwnershipProof) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                    Text("Onayla")
                }
            }
        }
    }
}

private fun resolveOwnershipProofUrl(url: String?): String? {
    return ApiConfig.resolveNullableMediaUrl(url)
}

private fun openOwnershipProof(context: android.content.Context, venueId: String, bytes: ByteArray) {
    try {
        val isPdf = bytes.size >= 5 && bytes.copyOfRange(0, 5).decodeToString() == "%PDF-"
        val isPng = bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val extension = when {
            isPdf -> "pdf"
            isPng -> "png"
            else -> "jpg"
        }
        val contentType = when (extension) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            else -> "image/jpeg"
        }
        val proofDirectory = File(context.cacheDir, "venue-proofs").apply { mkdirs() }
        val proofFile = File(proofDirectory, "$venueId.$extension").apply { writeBytes(bytes) }
        val proofUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", proofFile)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(proofUri, contentType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    } catch (_: Exception) {
        Toast.makeText(context, "Kanıt dosyası açılamadı.", Toast.LENGTH_SHORT).show()
    }
}
