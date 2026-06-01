package com.example.presentation.screens.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.User
import com.example.presentation.components.AppSearchBar
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedSearchScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onUserClick: (String) -> Unit,
    onEventClick: (String) -> Unit,
    onClubClick: (String) -> Unit,
    onVenueClick: (String) -> Unit
) {
    val events by viewModel.events.collectAsState()
    val venues by viewModel.venues.collectAsState()
    val clubs by viewModel.clubs.collectAsState()
    val categories by viewModel.categories.collectAsState()
    var query by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember { mutableStateOf("Tum") }
    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var recentSearches by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) { viewModel.refreshClubs() }
    LaunchedEffect(query) {
        val normalized = query.trim()
        if (normalized.length < 2) {
            users = emptyList()
            return@LaunchedEffect
        }
        delay(300)
        viewModel.searchUsers(normalized).onSuccess { users = it }
    }

    val normalized = query.trim()
    val cities = remember(events, venues) { (events.map { it.city } + venues.map { it.city }).filter { it.isNotBlank() }.distinct().sorted() }
    val filteredEvents = remember(events, normalized, selectedCity, selectedCategory, selectedDate) {
        events.filter {
            it.matches(normalized) &&
                (selectedCity == null || it.city.equals(selectedCity, true)) &&
                (selectedCategory == null || it.category.equals(selectedCategory, true)) &&
                when (selectedDate) {
                    "Bugun" -> it.startDate.isTodayDate()
                    "Hafta sonu" -> it.startDate.isWeekendDate()
                    else -> true
                }
        }
    }
    val filteredVenues = remember(venues, normalized, selectedCity) {
        venues.filter {
            (normalized.isBlank() || listOf(it.name, it.description, it.city, it.district).any { text -> text.contains(normalized, true) }) &&
                (selectedCity == null || it.city.equals(selectedCity, true))
        }
    }
    val filteredClubs = remember(clubs, normalized) {
        clubs.filter { normalized.isBlank() || it.name.contains(normalized, true) || it.description.contains(normalized, true) }
    }

    fun rememberSearch() {
        if (normalized.length >= 2) recentSearches = (listOf(normalized) + recentSearches.filterNot { it.equals(normalized, true) }).take(6)
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Gelismis Arama") },
            navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AppSearchBar(query, { query = it }, "Kullanici, etkinlik, kulup veya mekan ara", onClearClick = { query = "" }, onSearchAction = { rememberSearch() })
            SearchChips("Tarih", listOf("Tum", "Bugun", "Hafta sonu"), selectedDate) { selectedDate = it }
            SearchChips("Sehir", listOf("Tumu") + cities, selectedCity ?: "Tumu") { selectedCity = it.takeUnless { value -> value == "Tumu" } }
            SearchChips("Kategori", listOf("Tumu") + categories.map { it.name }, selectedCategory ?: "Tumu") { selectedCategory = it.takeUnless { value -> value == "Tumu" } }
            if (normalized.isBlank() && recentSearches.isNotEmpty()) {
                SearchChips("Son aramalar", recentSearches, "") { query = it }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (normalized.length >= 2) {
                    section("Kullanicilar", users, { it.id }) { SearchRow(Icons.Default.Person, it.fullName, "@${it.username}", it.avatarUrl) { rememberSearch(); onUserClick(it.id) } }
                }
                section("Etkinlikler", filteredEvents.take(12), { it.id }) { SearchRow(Icons.Default.Event, it.title, "${it.city} / ${it.district}") { rememberSearch(); onEventClick(it.id) } }
                section("Kulupler", filteredClubs.take(12), { it.id }) { SearchRow(Icons.Default.Group, it.name, "${it.memberCount} uye") { rememberSearch(); onClubClick(it.id) } }
                section("Mekanlar", filteredVenues.take(12), { it.id }) { SearchRow(Icons.Default.Place, it.name, "${it.city} / ${it.district}") { rememberSearch(); onVenueClick(it.id) } }
            }
        }
    }
}

@Composable
private fun SearchChips(title: String, values: List<String>, selected: String, onSelected: (String) -> Unit) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(title, modifier = Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(values) { value -> FilterChip(selected == value, { onSelected(value) }, { Text(value) }) }
        }
    }
}

private fun com.example.domain.model.Event.matches(query: String) =
    query.isBlank() || listOf(title, description, locationName, city, district).any { it.contains(query, true) }

private fun <T> androidx.compose.foundation.lazy.LazyListScope.section(title: String, values: List<T>, key: (T) -> Any, content: @Composable (T) -> Unit) {
    if (values.isEmpty()) return
    item { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
    items(values, key = key) { content(it) }
}

@Composable
private fun SearchRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, imageUrl: String? = null, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(8.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (imageUrl != null) AsyncImage(imageUrl, title, Modifier.size(42.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            else Icon(icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(12.dp))
            Column { Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(subtitle, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun String.parseSearchEventDate(): Calendar? {
    val parser = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR"))
    return runCatching {
        Calendar.getInstance().apply { time = parser.parse(this@parseSearchEventDate) ?: return null }
    }.getOrNull()
}

private fun String.isTodayDate(): Boolean {
    val eventCalendar = parseSearchEventDate() ?: return false
    val today = Calendar.getInstance()
    return eventCalendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        eventCalendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
}

private fun String.isWeekendDate(): Boolean {
    val eventCalendar = parseSearchEventDate() ?: return false
    return eventCalendar.get(Calendar.DAY_OF_WEEK) in listOf(Calendar.SATURDAY, Calendar.SUNDAY)
}
