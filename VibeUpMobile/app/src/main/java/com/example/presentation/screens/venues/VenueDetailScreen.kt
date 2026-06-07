package com.example.presentation.screens.venues

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Venue
import com.example.domain.model.VenueSlot
import com.example.presentation.components.RatingBadge
import com.example.presentation.viewmodel.AppViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueDetailScreen(
    viewModel: AppViewModel,
    venueId: String,
    onBackClick: () -> Unit,
    onReserveClick: (venueId: String, slotId: String, startTime: String, endTime: String, price: Double) -> Unit,
    onReportVenue: (String) -> Unit = {},
    onOpenTeams: () -> Unit = {}
) {
    val context = LocalContext.current
    var venue by remember(venueId) { mutableStateOf<Venue?>(null) }
    LaunchedEffect(venueId) {
        venue = viewModel.getVenueDetail(venueId)
    }
    val reviews by produceState(initialValue = emptyList<com.example.domain.model.Review>(), venueId) {
        value = viewModel.getVenueReviews(venueId)
    }

    val days = remember { (0..2).map { LocalDate.now().plusDays(it.toLong()) } }
    var selectedDate by remember { mutableStateOf(days.first()) }
    var displayedSlots by remember { mutableStateOf<List<VenueSlot>>(emptyList()) }
    var selectedSlot by remember { mutableStateOf<VenueSlot?>(null) }
    LaunchedEffect(venueId, selectedDate) {
        displayedSlots = viewModel.getVenueAvailability(venueId, selectedDate.toString())
        selectedSlot = displayedSlots.firstOrNull { it.isAvailable }
    }

    val venueDetail = venue

    if (venueDetail == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Mekan bulunamadı.", fontWeight = FontWeight.Bold)
        }
        return
    }

    Scaffold(
        topBar = {
            TopBarOverlay(
                viewModel = viewModel,
                venueName = venueDetail.name,
                onBackClick = onBackClick,
                isFavorite = venueDetail.isFavoriteByCurrentUser,
                onFavoriteClick = {
                    viewModel.toggleVenueFavorite(venueDetail) { result ->
                        result.onSuccess { venue = it }
                        result.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                    }
                },
                onReportClick = { onReportVenue(venueId) }
            )
        },
        bottomBar = {
            // Persistent booking bottom panel
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Seçilen Saat Tutarı",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = selectedSlot?.let { "${it.price.toInt()} ₺" } ?: "${venueDetail.pricePerHour.toInt()} ₺",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = {
                            selectedSlot?.let { slot ->
                                onReserveClick(
                                    venueDetail.id,
                                    slot.id,
                                    slot.startTime,
                                    slot.endTime,
                                    slot.price
                                )
                            } ?: run {
                                Toast.makeText(context, "Lütfen müsait bir saat dilimi seçin.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp)
                            .height(52.dp)
                    ) {
                        Text("Rezervasyon Yap", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Hero visual element
            AsyncImage(
                model = venueDetail.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )

            Column(modifier = Modifier.padding(16.dp)) {
                // 2. Title Name & Rating info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = venueDetail.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.weight(1f)
                    )
                    RatingBadge(rating = venueDetail.rating)
                }
                
                Text(
                    text = "${venueDetail.type} • ${venueDetail.district}, ${venueDetail.city}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                if (venueDetail.isVerified) {
                    Text("Dogrulanmis Isletme", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                VenueTrustBadges(venue = venueDetail)
                Spacer(modifier = Modifier.height(16.dp))

                // 3. Description detail
                Text(
                    text = "İşletme Detayları",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = venueDetail.description,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))
                TeamMatchBridgeCard(
                    venue = venueDetail,
                    onOpenTeams = onOpenTeams,
                    onFindOpponent = {
                        Toast.makeText(context, "Rakip bulma akisi icin takimlar ekranina yonlendiriliyorsun.", Toast.LENGTH_SHORT).show()
                        onOpenTeams()
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                SmartVenueValueCard(venue = venueDetail)

                if (venueDetail.galleryImageUrls.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Foto Galerisi", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        venueDetail.galleryImageUrls.take(3).forEach { imageUrl ->
                            AsyncImage(model = imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).height(82.dp).clip(RoundedCornerShape(8.dp)))
                        }
                    }
                }
                if (venueDetail.amenities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Imkanlar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(venueDetail.amenities.joinToString(" • "), style = MaterialTheme.typography.bodyMedium)
                }
                if (venueDetail.rules.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Isletme Kurallari", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    venueDetail.rules.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }

                if (reviews.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Saha Degerlendirmeleri", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    reviews.take(5).forEach { review ->
                        Text("${"★".repeat(review.rating)} ${review.reviewerUser.fullName}: ${review.comment}", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // 4. Map and Address Cards matching details requirement
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Adres & Ulaşım Bilgisi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 2.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = venueDetail.address, style = MaterialTheme.typography.bodyMedium)
                        }
                        
                        // Simulated Mini GPS Map Area
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            // Map illustrative layer
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Gezinti Navigasyon Haritası", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val location = "${venueDetail.latitude},${venueDetail.longitude}"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$location?q=$location(${Uri.encode(venueDetail.name)})")))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Haritada Ac") }
                    }
                }

                // 5. Calendar picker date cards wrapper
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Rezervasyon Günü Seçin",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    days.forEach { day ->
                        val isSel = selectedDate == day
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDate = day }
                        ) {
                            Text(
                                text = day.format(DateTimeFormatter.ofPattern("dd MMM EEE")),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // 6. Hourly slot picker (Displays 18:00 - 19:00, 19:00 - 20:00, etc. in responsive layout)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Müsait Saat Dilimleri",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Rezervasyon yapmak istediğiniz saat aralığını seçin",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Custom Flex Row columns for available slots representation
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    displayedSlots.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { slot ->
                                val scoreSelected = selectedSlot?.id == slot.id
                                val containerColor = when {
                                    !slot.isAvailable -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    scoreSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val borderCol = when {
                                    !slot.isAvailable -> Color.Transparent
                                    scoreSelected -> Color.Transparent
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                }
                                val fontColor = when {
                                    !slot.isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant
                                    scoreSelected -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = containerColor),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, borderCol),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = slot.isAvailable) {
                                            selectedSlot = slot
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${slot.startTime} - ${slot.endTime}",
                                            fontWeight = FontWeight.Bold,
                                            color = fontColor
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (slot.isAvailable) "${slot.price.toInt()} ₺" else "Dolu",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (slot.isAvailable && !scoreSelected) MaterialTheme.colorScheme.primary else fontColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun VenueTrustBadges(venue: Venue) {
    val badges = buildList {
        if (venue.isVerified) add("Dogrulanmis")
        if (venue.rating >= 4.5) add("Yuksek puan")
        if (venue.hasAvailableSlotToday) add("Bugun musait")
        if (venue.pricePerHour <= 1200.0) add("Iyi fiyat")
        if (venue.availableSlots.count { it.isAvailable } >= 3) add("Bol slot")
    }.ifEmpty { listOf("Yeni mekan") }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        badges.take(3).forEach { badge ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ) {
                Text(
                    badge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SmartVenueValueCard(venue: Venue) {
    val availableCount = venue.availableSlots.count { it.isAvailable }
    val suggestedPrice = when {
        availableCount <= 1 -> venue.pricePerHour * 1.08
        availableCount >= 5 -> venue.pricePerHour * 0.92
        else -> venue.pricePerHour
    }
    val priceHint = when {
        suggestedPrice > venue.pricePerHour -> "Talep yuksek gorunuyor; son slotlarda fiyat guclu kalabilir."
        suggestedPrice < venue.pricePerHour -> "Bos slot fazla; erken rezervasyon icin firsatli saat yakalanabilir."
        else -> "Fiyat ve musaitlik dengeli gorunuyor."
    }

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Akilli Saha Degeri", fontWeight = FontWeight.ExtraBold)
                    Text(priceHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ValueMiniTile("Musait", availableCount.toString(), Modifier.weight(1f))
                ValueMiniTile("Oneri", "${suggestedPrice.toInt()} TL", Modifier.weight(1f))
                ValueMiniTile("Sadakat", if (venue.isFavoriteByCurrentUser) "Takipte" else "Rozet kazan", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ValueMiniTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TeamMatchBridgeCard(
    venue: Venue,
    onOpenTeams: () -> Unit,
    onFindOpponent: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Takim / Eslesme Baglantisi", fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${venue.name} icin takim kur, kadronu cagir veya rakip bul.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenTeams, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Groups, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Takimlar")
                }
                Button(onClick = onFindOpponent, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.SportsSoccer, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rakip Bul")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarOverlay(
    viewModel: AppViewModel,
    venueName: String,
    onBackClick: () -> Unit,
    isFavorite: Boolean = false,
    onFavoriteClick: () -> Unit = {},
    onReportClick: () -> Unit = {}
) {
    TopAppBar(
        title = { Text(venueName, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
            }
        },
        actions = {
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onReportClick) {
                Icon(Icons.Default.Flag, contentDescription = "Şikayet et")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}
