package com.example.presentation.screens.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Event
import com.example.presentation.components.*
import com.example.presentation.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    viewModel: AppViewModel,
    preselectedCategory: String? = null,
    onEventClick: (String) -> Unit
) {
    val events by viewModel.events.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterChip by remember { mutableStateOf(preselectedCategory ?: "Hepsi") }

    val filterChips = listOf(
        "Hepsi", 
        "Bugün", 
        "Hafta sonu", 
        "Futbol", 
        "Basketbol",
        "Kahve", 
        "Voleybol", 
        "Sinema", 
        "Tenis", 
        "Yürüyüş",
        "Ücretsiz"
    )

    // Dynamic filtering logic
    val filteredEvents = remember(events, searchQuery, selectedFilterChip) {
        events.filter { event ->
            // Search query filter
            val matchesSearch = event.title.contains(searchQuery, ignoreCase = true) ||
                    event.description.contains(searchQuery, ignoreCase = true) ||
                    event.locationName.contains(searchQuery, ignoreCase = true)

            // Category & Time chips filter
            val matchesChip = when (selectedFilterChip) {
                "Hepsi" -> true
                "Ücretsiz" -> event.pricePerPerson == 0.0
                "Bugün" -> event.startDate.isTodayDate()
                "Hafta sonu" -> event.startDate.isWeekendDate()
                else -> event.category.lowercase() == selectedFilterChip.lowercase()
            }

            matchesSearch && matchesChip
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // High fidelity Small Top Bar
        AppSmallTopBar(
            title = "Sosyalleş & Keşfet"
        )

        // Unified Design Search bar input
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            AppSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Anahtar kelime veya ilçe ara...",
                onClearClick = { searchQuery = "" },
                onSearchAction = { /* Triggered on soft keyboard action */ }
            )
        }

        // Horizontal filter chips row utilizing our custom FilterChipRow component
        Box(modifier = Modifier.padding(vertical = 4.dp)) {
            FilterChipRow(
                categories = filterChips,
                selectedCategory = selectedFilterChip,
                onCategorySelected = { selectedFilterChip = it }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Result count label
        Text(
            text = "${filteredEvents.size} Akış Bulundu",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            ),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        // Events flow listing
        if (filteredEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    message = "Aradığınız kriterlerde eşleşen sonuç bulunamadı. Lütfen yeni kelimeler girmeyi deneyin."
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredEvents, key = { it.id }) { event ->
                    ElevatedEventCard(event = event, onClick = { onEventClick(event.id) })
                }
            }
        }
    }
}

private fun String.parseEventDate(): Calendar? {
    val parser = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR"))
    return runCatching {
        Calendar.getInstance().apply {
            time = parser.parse(this@parseEventDate) ?: return null
        }
    }.getOrNull()
}

private fun String.isTodayDate(): Boolean {
    val eventCalendar = parseEventDate() ?: return false
    val today = Calendar.getInstance()
    return eventCalendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        eventCalendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
}

private fun String.isWeekendDate(): Boolean {
    val eventCalendar = parseEventDate() ?: return false
    return eventCalendar.get(Calendar.DAY_OF_WEEK) in listOf(Calendar.SATURDAY, Calendar.SUNDAY)
}

@Composable
fun ElevatedEventCard(
    event: Event,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Category & Price Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val catColor = getCategoryColor(event.category)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(catColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CategoryIcon(category = event.category, tint = catColor, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = event.category,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = catColor
                        )
                    )
                }
                
                Text(
                    text = if (event.pricePerPerson == 0.0) "Ücretsiz" else "${event.pricePerPerson.toInt()} ₺",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Event Title
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 26.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Description
            Text(
                text = event.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
            )

            // Date, Location, Slots info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Date Time row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = event.startDate,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                    
                    // Location row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${event.district}, ${event.city}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                // Call to action info
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val remaining = event.maxParticipants - event.currentParticipants
                    Text(
                        text = if (remaining <= 0) "Yer Kalmadı" else "$remaining Kişilik Kontenjan",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (remaining <= 3 && remaining > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Düzenleyen: ${event.organizerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = event.organizerRating.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}
