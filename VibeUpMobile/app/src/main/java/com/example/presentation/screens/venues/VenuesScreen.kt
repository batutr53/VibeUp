package com.example.presentation.screens.venues

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Venue
import com.example.presentation.components.EmptyState
import com.example.presentation.components.VenueRow
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenuesScreen(
    viewModel: AppViewModel,
    onVenueClick: (String) -> Unit
) {
    val venues by viewModel.venues.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("Hepsi") }
    var sortOrder by remember { mutableStateOf("Önerilen") }
    var maxPrice by remember { mutableStateOf<Double?>(null) }
    var onlyAvailable by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val typeFilters = listOf("Hepsi", "Halı Saha", "Tenis Kortu", "Voleybol Sahası", "Basketbol Sahası", "Masa Tenisi", "Sosyal Mekan", "Sinema")
    val sortFilters = listOf("Önerilen", "En Yakın", "En Uygun Fiyat", "En Yüksek Puan", "Müsait Olanlar")

    // Dynamic filtering and sorting calculations
    val processedVenues = remember(venues, searchQuery, selectedTypeFilter, sortOrder, maxPrice, onlyAvailable) {
        var filtered = venues.filter { venue ->
            val matchesQuery = venue.name.contains(searchQuery, ignoreCase = true) ||
                    venue.district.contains(searchQuery, ignoreCase = true) ||
                    venue.description.contains(searchQuery, ignoreCase = true)

            val matchesType = if (selectedTypeFilter == "Hepsi") {
                true
            } else {
                venue.type.lowercase().trim() == selectedTypeFilter.lowercase().trim()
            }

            matchesQuery &&
                    matchesType &&
                    (maxPrice == null || venue.pricePerHour <= maxPrice!!) &&
                    (!onlyAvailable || venue.hasAvailableSlotToday || venue.availableSlots.any { it.isAvailable })
        }

        // Apply sorting
        filtered = when (sortOrder) {
            "En Yakın" -> filtered.sortedWith(compareBy<Venue> { it.distanceKm ?: Double.MAX_VALUE }.thenBy { it.name })
            "En Uygun Fiyat" -> filtered.sortedBy { it.pricePerHour }
            "En Yüksek Puan" -> filtered.sortedByDescending { it.rating }
            "Müsait Olanlar" -> filtered.sortedByDescending { it.hasAvailableSlotToday || it.availableSlots.any { slot -> slot.isAvailable } }
            else -> filtered
        }

        filtered
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                isRefreshing = true
                viewModel.refreshAll()
                delay(800)
                isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App top bar
        TopAppBar(
            title = {
                Text(
                    "Saha & Mekan Rezervasyonu",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        // Search Bar Row
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Branşa, isme veya ilçeye göre ara...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Sıfırla")
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Horizontal Category Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(typeFilters) { filter ->
                val isSelected = selectedTypeFilter == filter
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTypeFilter = filter },
                    label = { Text(filter) },
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        // Horizontal Sort Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(sortFilters) { sort ->
                val isSelected = sortOrder == sort
                ChoiceChip(
                    selected = isSelected,
                    onClick = { sortOrder = sort },
                    label = { Text(sort) },
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                    )
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(selected = onlyAvailable, onClick = { onlyAvailable = !onlyAvailable }, label = { Text("Bugun musait") })
            }
            items(listOf(null to "Tum fiyatlar", 750.0 to "750 TL alti", 1500.0 to "1500 TL alti", 2500.0 to "2500 TL alti")) { (value, label) ->
                FilterChip(selected = maxPrice == value, onClick = { maxPrice = value }, label = { Text(label) })
            }
        }

        // Result count header
        Text(
            text = "${processedVenues.size} Tesis Listeleniyor",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)
        )

        // Render listings
        if (processedVenues.isEmpty()) {
            EmptyState(
                message = "Seçilen filtrelerde uygun saha veya işletme bulunamadı.",
                icon = Icons.Default.Map
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(processedVenues, key = { it.id }) { venue ->
                    VenueRow(venue = venue, onClick = { onVenueClick(venue.id) })
                }
            }
        }
    }
    }
}

@Composable
fun ChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    shape: RoundedCornerShape,
    colors: SelectableChipColors,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        shape = shape,
        colors = colors,
        modifier = modifier
    )
}
